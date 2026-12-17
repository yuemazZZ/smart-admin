/*
 * SSE 连接工具（uni-app）
 *
 * 说明：
 * 1. H5 / 支持 EventSource 的 WebView：使用 EventSource 建立连接（Query 参数携带 Token，
 *    后端 Sa-Token 默认支持从请求参数读取 token）；
 * 2. 不支持 EventSource 时，尝试使用 uni.request 的 enableChunked + onChunkReceived 流式读取并携带 Authorization 请求头；
 * 3. 后端连接地址：GET /client/sse/connect?channel=xxx&clientId=xxx。
 */
import { USER_TOKEN } from '@/constants/local-storage-key-const';

const SSE_CLIENT_ID_KEY = 'smart_app_sse_client_id';
const MAX_RECONNECT_COUNT = 5;
const RECONNECT_DELAY = 5000;

let eventSource = null;
let requestTask = null;
let reconnectTimer = null;
let reconnectCount = 0;
let closed = true;
let currentOptions = {};
const listeners = new Set();

/**
 * 初始化 SSE 连接（重复调用会先关闭旧连接）
 */
export function initSSE(options = {}) {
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
  if (eventSource) {
    try {
      eventSource.close();
    } catch (e) {
      // 忽略关闭异常
    }
    eventSource = null;
  }
  if (requestTask) {
    try {
      requestTask.abort && requestTask.abort();
    } catch (e) {
      // 忽略关闭异常
    }
    requestTask = null;
  }
}

/**
 * 注册 SSE 消息监听，返回取消监听函数
 */
export function addSseListener(handler) {
  listeners.add(handler);
  return () => listeners.delete(handler);
}

/**
 * 主动调用后端断开当前 SSE 连接
 */
export function disconnectSSE(channel, clientId) {
  const token = getToken();
  closeSSE();
  if (!token) {
    return;
  }
  const finalChannel = channel || currentOptions.channel || getDefaultChannel();
  const finalClientId = clientId || currentOptions.clientId || getClientId();
  uni.request({
    url: `${getBaseUrl()}/client/sse/disconnect?channel=${encodeURIComponent(finalChannel)}&clientId=${encodeURIComponent(finalClientId)}`,
    method: 'GET',
    header: {
      Authorization: 'Bearer ' + token,
    },
  });
}

function connect() {
  if (closed) {
    return;
  }
  const token = getToken();
  if (!token) {
    return;
  }
  if (typeof EventSource !== 'undefined') {
    connectByEventSource(token);
  } else {
    connectByChunkedRequest(token);
  }
}

function connectByEventSource(token) {
  const channel = currentOptions.channel || getDefaultChannel();
  const clientId = currentOptions.clientId || getClientId();
  const url =
    `${getBaseUrl()}/client/sse/connect` +
    `?Authorization=${encodeURIComponent('Bearer ' + token)}` +
    `&channel=${encodeURIComponent(channel)}` +
    `&clientId=${encodeURIComponent(clientId)}`;

  eventSource = new EventSource(url);
  eventSource.onopen = () => {
    reconnectCount = 0;
  };
  eventSource.onmessage = (event) => {
    dispatchEvent('message', parseData(event.data));
  };
  eventSource.addEventListener('connected', (event) => {
    reconnectCount = 0;
    dispatchEvent('connected', parseData(event.data));
  });
  eventSource.addEventListener('notice', (event) => {
    dispatchEvent('notice', parseData(event.data));
  });
  eventSource.addEventListener('system', (event) => {
    dispatchEvent('system', parseData(event.data));
  });
  eventSource.onerror = () => {
    if (eventSource) {
      try {
        eventSource.close();
      } catch (e) {
        // 忽略关闭异常
      }
      eventSource = null;
    }
    scheduleReconnect();
  };
}

function connectByChunkedRequest(token) {
  const channel = currentOptions.channel || getDefaultChannel();
  const clientId = currentOptions.clientId || getClientId();
  const url = `${getBaseUrl()}/client/sse/connect?channel=${encodeURIComponent(channel)}&clientId=${encodeURIComponent(clientId)}`;

  if (typeof uni === 'undefined' || !uni.request) {
    console.warn('当前平台不支持 SSE 连接');
    return;
  }

  let buffer = '';
  requestTask = uni.request({
    url,
    method: 'GET',
    header: {
      Authorization: 'Bearer ' + token,
      Accept: 'text/event-stream',
    },
    enableChunked: true,
    success: () => {
      if (!closed) {
        scheduleReconnect();
      }
    },
    fail: () => {
      if (!closed) {
        scheduleReconnect();
      }
    },
  });

  if (requestTask && typeof requestTask.onChunkReceived === 'function') {
    requestTask.onChunkReceived((res) => {
      const chunk = decodeChunk(res.data);
      if (!chunk) {
        return;
      }
      buffer += chunk;
      buffer = buffer.replace(/\r\n/g, '\n');
      let boundary = buffer.indexOf('\n\n');
      while (boundary !== -1) {
        const rawEvent = buffer.slice(0, boundary);
        buffer = buffer.slice(boundary + 2);
        handleRawEvent(rawEvent);
        boundary = buffer.indexOf('\n\n');
      }
    });
  } else {
    console.warn('当前平台不支持 SSE 流式请求，请使用 H5 或支持 EventSource 的 WebView');
    try {
      requestTask && requestTask.abort && requestTask.abort();
    } catch (e) {
      // 忽略关闭异常
    }
    requestTask = null;
  }
}

function handleRawEvent(rawEvent) {
  if (!rawEvent) {
    return;
  }
  let eventName = 'message';
  const dataLines = [];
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
  dispatchEvent(eventName, parseData(dataLines.join('\n')));
}

function parseData(text) {
  try {
    return JSON.parse(text);
  } catch (e) {
    return text;
  }
}

function dispatchEvent(eventName, data) {
  if (eventName === 'connected') {
    reconnectCount = 0;
  }
  if (currentOptions.showNotification !== false && (eventName === 'message' || eventName === 'notice')) {
    const content =
      data && typeof data === 'object' ? data.content || data.message || JSON.stringify(data) : String(data || '');
    if (content) {
      uni.showToast({
        title: String(content),
        icon: 'none',
        duration: 2500,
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

function decodeChunk(data) {
  if (typeof data === 'string') {
    return data;
  }
  if (typeof TextDecoder !== 'undefined' && data instanceof ArrayBuffer) {
    return new TextDecoder('utf-8').decode(new Uint8Array(data), { stream: true });
  }
  if (data instanceof ArrayBuffer) {
    try {
      return decodeURIComponent(escape(String.fromCharCode.apply(null, new Uint8Array(data))));
    } catch (e) {
      return '';
    }
  }
  return '';
}

function getToken() {
  return uni.getStorageSync(USER_TOKEN) || '';
}

function getBaseUrl() {
  return (import.meta.env.VITE_APP_API_URL || '').replace(/\/+$/, '');
}

function getDefaultChannel() {
  return import.meta.env.VITE_APP_SSE_CHANNEL || 'app';
}

function getClientId() {
  try {
    let clientId = uni.getStorageSync(SSE_CLIENT_ID_KEY);
    if (!clientId) {
      clientId = `${Date.now()}-${Math.random().toString(36).slice(2, 12)}`;
      uni.setStorageSync(SSE_CLIENT_ID_KEY, clientId);
    }
    return clientId;
  } catch (e) {
    return `${Date.now()}-${Math.random().toString(36).slice(2, 12)}`;
  }
}
