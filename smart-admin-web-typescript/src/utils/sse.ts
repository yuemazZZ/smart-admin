/*
 * SSE 连接工具
 *
 * 说明：
 * 1. 浏览器原生 EventSource 不能设置 Authorization 请求头，这里使用 fetch + ReadableStream
 *    携带 Header Token 建立 SSE 连接；
 * 2. 支持断线重连、心跳注释忽略、多事件解析、connected 事件重置重试次数；
 * 3. 后端连接地址：GET /client/sse/connect?channel=xxx&clientId=xxx。
 */
import { notification } from 'ant-design-vue';
import { localRead } from '/@/utils/local-util';
import LocalStorageKeyConst from '/@/constants/local-storage-key-const';

export type SseMessageHandler = (eventName: string, data: any) => void;

export interface SseInitOptions {
  // 频道，默认取 VITE_APP_SSE_CHANNEL
  channel?: string;
  // 客户端标识，默认当前标签页自动生成
  clientId?: string;
  // 是否弹出消息通知，默认 true
  showNotification?: boolean;
  // 消息回调
  onMessage?: SseMessageHandler;
}

const SSE_CLIENT_ID_KEY = 'smart_admin_sse_client_id';
const MAX_RECONNECT_COUNT = 5;
const RECONNECT_DELAY = 5000;

let abortController: AbortController | null = null;
let reconnectTimer: ReturnType<typeof setTimeout> | null = null;
let reconnectCount = 0;
let closed = true;
let currentOptions: SseInitOptions = {};
const listeners = new Set<SseMessageHandler>();

/**
 * 初始化 SSE 连接（重复调用会先关闭旧连接）
 */
export function initSSE(options: SseInitOptions = {}) {
  if (import.meta.env.VITE_APP_SSE === 'false') {
    return;
  }
  closeSSE();
  currentOptions = options;
  closed = false;
  reconnectCount = 0;
  connect();
}

/**
 * 关闭 SSE 连接（不触发重连）
 */
export function closeSSE() {
  closed = true;
  if (reconnectTimer) {
    clearTimeout(reconnectTimer);
    reconnectTimer = null;
  }
  if (abortController) {
    abortController.abort();
    abortController = null;
  }
}

/**
 * 注册 SSE 消息监听，返回取消监听函数
 */
export function addSseListener(handler: SseMessageHandler) {
  listeners.add(handler);
  return () => listeners.delete(handler);
}

/**
 * 主动调用后端断开当前 SSE 连接（退出登录时后端也会根据 Token 自动关闭）
 */
export async function disconnectSSE(channel?: string, clientId?: string) {
  closeSSE();
  const token = localRead(LocalStorageKeyConst.USER_TOKEN);
  if (!token) {
    return;
  }
  const finalChannel = channel || currentOptions.channel || getDefaultChannel();
  const finalClientId = clientId || currentOptions.clientId || getClientId();
  try {
    await fetch(
      `${getBaseUrl()}/client/sse/disconnect?channel=${encodeURIComponent(finalChannel)}&clientId=${encodeURIComponent(finalClientId)}`,
      {
        method: 'GET',
        headers: { Authorization: 'Bearer ' + token },
      }
    );
  } catch (e) {
    // 忽略断开连接异常
  }
}

async function connect() {
  if (closed) {
    return;
  }
  const token = localRead(LocalStorageKeyConst.USER_TOKEN);
  if (!token) {
    return;
  }

  const channel = currentOptions.channel || getDefaultChannel();
  const clientId = currentOptions.clientId || getClientId();
  const url = `${getBaseUrl()}/client/sse/connect?channel=${encodeURIComponent(channel)}&clientId=${encodeURIComponent(clientId)}`;
  abortController = new AbortController();
  try {
    const response = await fetch(url, {
      method: 'GET',
      headers: {
        Authorization: 'Bearer ' + token,
        Accept: 'text/event-stream',
      },
      signal: abortController.signal,
      cache: 'no-store',
    });
    const contentType = response.headers.get('content-type') || '';
    if (!response.ok || !contentType.includes('text/event-stream')) {
      let body: any = null;
      try {
        body = await response.json();
      } catch (e) {
        // 非 JSON 响应
      }
      // 登录失效不再重连
      if (body && (body.code === 30007 || body.code === 30008 || body.code === 30012)) {
        closeSSE();
        return;
      }
      throw new Error(body && body.msg ? body.msg : `SSE 连接失败(${response.status})`);
    }
    reconnectCount = 0;
    await readStream(response.body);
    if (!closed) {
      scheduleReconnect();
    }
  } catch (e: any) {
    if (closed || e?.name === 'AbortError') {
      return;
    }
    console.warn('SSE 连接异常:', e?.message || e);
    scheduleReconnect();
  }
}

async function readStream(body: ReadableStream<Uint8Array> | null) {
  if (!body) {
    throw new Error('SSE 响应流为空');
  }
  const reader = body.getReader();
  const decoder = new TextDecoder('utf-8');
  let buffer = '';
  while (true) {
    const { value, done } = await reader.read();
    if (done) {
      break;
    }
    buffer += decoder.decode(value, { stream: true });
    buffer = buffer.replace(/\r\n/g, '\n');
    let boundary = buffer.indexOf('\n\n');
    while (boundary !== -1) {
      const rawEvent = buffer.slice(0, boundary);
      buffer = buffer.slice(boundary + 2);
      handleRawEvent(rawEvent);
      boundary = buffer.indexOf('\n\n');
    }
  }
  buffer += decoder.decode();
  if (buffer.trim()) {
    handleRawEvent(buffer);
  }
}

function handleRawEvent(rawEvent: string) {
  if (!rawEvent) {
    return;
  }
  let eventName = 'message';
  const dataLines: string[] = [];
  rawEvent.split('\n').forEach((line) => {
    if (!line || line.startsWith(':')) {
      // 心跳注释行
      return;
    }
    const index = line.indexOf(':');
    const field = index === -1 ? line : line.slice(0, index);
    let value = index === -1 ? '' : line.slice(index + 1);
    if (value.startsWith(' ')) {
      value = value.slice(1);
    }
    if (field === 'event') {
      eventName = value || 'message';
    } else if (field === 'data') {
      dataLines.push(value);
    }
  });
  if (!dataLines.length) {
    return;
  }
  const text = dataLines.join('\n');
  let data: any = text;
  try {
    data = JSON.parse(text);
  } catch (e) {
    // 非 JSON 数据按字符串处理
  }
  dispatchEvent(eventName, data);
}

function dispatchEvent(eventName: string, data: any) {
  if (eventName === 'connected') {
    reconnectCount = 0;
  }
  if (currentOptions.showNotification !== false && (eventName === 'message' || eventName === 'notice')) {
    const content =
      data && typeof data === 'object'
        ? data.content ?? data.message ?? JSON.stringify(data)
        : String(data ?? '');
    if (content) {
      notification.info({
        message: '消息',
        description: String(content),
        duration: 3,
      });
    }
  }
  if (currentOptions.onMessage) {
    try {
      currentOptions.onMessage(eventName, data);
    } catch (e) {
      console.error('SSE onMessage 回调异常:', e);
    }
  }
  listeners.forEach((handler) => {
    try {
      handler(eventName, data);
    } catch (e) {
      console.error('SSE 监听器异常:', e);
    }
  });
}

function scheduleReconnect() {
  if (closed || reconnectTimer) {
    return;
  }
  if (reconnectCount >= MAX_RECONNECT_COUNT) {
    console.warn('SSE 重连次数已达上限，停止重连');
    return;
  }
  reconnectCount++;
  reconnectTimer = setTimeout(() => {
    reconnectTimer = null;
    connect();
  }, RECONNECT_DELAY);
}

function getBaseUrl() {
  return (import.meta.env.VITE_APP_API_URL || '').replace(/\/+$/, '');
}

function getDefaultChannel() {
  return import.meta.env.VITE_APP_SSE_CHANNEL || 'admin';
}

function getClientId() {
  try {
    let clientId = sessionStorage.getItem(SSE_CLIENT_ID_KEY);
    if (!clientId) {
      clientId =
        typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function'
          ? crypto.randomUUID()
          : `${Date.now()}-${Math.random().toString(36).slice(2, 12)}`;
      sessionStorage.setItem(SSE_CLIENT_ID_KEY, clientId);
    }
    return clientId;
  } catch (e) {
    return `${Date.now()}-${Math.random().toString(36).slice(2, 12)}`;
  }
}
