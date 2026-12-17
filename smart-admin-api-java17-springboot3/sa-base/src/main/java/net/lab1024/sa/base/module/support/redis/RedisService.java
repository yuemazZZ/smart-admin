package net.lab1024.sa.base.module.support.redis;

import com.alibaba.fastjson.JSON;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import net.lab1024.sa.base.common.domain.SystemEnvironment;
import net.lab1024.sa.base.common.enumeration.SystemEnvironmentEnum;
import net.lab1024.sa.base.common.util.SmartStringUtil;
import net.lab1024.sa.base.constant.RedisKeyConst;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * Redis 常用操作封装
 * <p>
 * 字符串操作基于 StringRedisTemplate（用于验证码、登录验证码、普通字符串缓存）；
 * 对象、Hash、List、Set、ZSet 操作基于 RedisTemplate（Jackson JSON 序列化）。
 *
 * @Author 1024创新实验室: 罗伊
 * @Date 2020/8/25 21:57
 * @Wechat zhuoda1024
 * @Email lab1024@163.com
 * @Copyright <a href="https://1024lab.net">1024创新实验室</a>
 */
@Slf4j
@Service
public class RedisService {

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Resource
    private RedisTemplate<String, Object> redisTemplate;

    @Resource
    private SystemEnvironment systemEnvironment;

    private ValueOperations<String, String> stringOps() {
        return stringRedisTemplate.opsForValue();
    }

    /**
     * 生成带项目名与环境前缀的 Redis key
     */
    public String generateRedisKey(String prefix, String key) {
        SystemEnvironmentEnum currentEnvironment = systemEnvironment.getCurrentEnvironment();
        return systemEnvironment.getProjectName() + RedisKeyConst.SEPARATOR + currentEnvironment.getValue() + RedisKeyConst.SEPARATOR + prefix + key;
    }

    /**
     * 去掉 Redis key 的全局前缀，返回业务部分
     */
    public static String redisKeyParse(String redisKey) {
        if (SmartStringUtil.isBlank(redisKey)) {
            return "";
        }
        int index = redisKey.lastIndexOf(RedisKeyConst.SEPARATOR);
        if (index < 1) {
            return redisKey;
        }
        return redisKey.substring(index + 1);
    }

    /**
     * 获取当天剩余的秒数
     */
    public static long currentDaySecond() {
        return ChronoUnit.SECONDS.between(LocalDateTime.now(), LocalDateTime.of(LocalDate.now(), LocalTime.MAX));
    }

    // ============================ 通用 Key 操作 ============================

    /**
     * 指定缓存失效时间
     *
     * @param key  键
     * @param time 时间(秒)
     */
    public boolean expire(String key, long time) {
        return Boolean.TRUE.equals(stringRedisTemplate.expire(key, time, TimeUnit.SECONDS));
    }

    /**
     * 指定缓存失效时间
     */
    public boolean expire(String key, long timeout, TimeUnit unit) {
        return Boolean.TRUE.equals(stringRedisTemplate.expire(key, timeout, unit));
    }

    /**
     * 根据 key 获取过期时间
     *
     * @return 时间(秒)，-1 代表永久有效，-2 代表 key 不存在
     */
    public long getExpire(String key) {
        Long expire = stringRedisTemplate.getExpire(key, TimeUnit.SECONDS);
        return expire == null ? -2 : expire;
    }

    /**
     * 根据 key 获取过期时间
     *
     * @return 时间(单位由 unit 指定)，-1 代表永久有效，-2 代表 key 不存在
     */
    public long getExpire(String key, TimeUnit unit) {
        Long expire = stringRedisTemplate.getExpire(key, unit);
        return expire == null ? -2 : expire;
    }

    /**
     * 判断 key 是否存在
     */
    public boolean hasKey(String key) {
        return Boolean.TRUE.equals(stringRedisTemplate.hasKey(key));
    }

    /**
     * 删除缓存，可以传一个值或多个
     */
    public void delete(String... key) {
        if (key == null || key.length == 0) {
            return;
        }
        if (key.length == 1) {
            stringRedisTemplate.delete(key[0]);
        } else {
            stringRedisTemplate.delete(Arrays.asList(key));
        }
    }

    /**
     * 批量删除缓存
     */
    public void delete(List<String> keyList) {
        if (CollectionUtils.isEmpty(keyList)) {
            return;
        }
        stringRedisTemplate.delete(keyList);
    }

    /**
     * 按模式删除缓存（使用 SCAN，避免 KEYS 阻塞 Redis）
     *
     * @param pattern 匹配模式，如 cache:user:*
     */
    public long deleteByPattern(String pattern) {
        if (SmartStringUtil.isBlank(pattern)) {
            return 0;
        }
        List<String> keys = new ArrayList<>();
        ScanOptions options = ScanOptions.scanOptions().match(pattern).count(1000).build();
        try (Cursor<String> cursor = stringRedisTemplate.scan(options)) {
            while (cursor.hasNext()) {
                keys.add(cursor.next());
            }
        }
        if (keys.isEmpty()) {
            return 0;
        }
        Long deleteCount = stringRedisTemplate.delete(keys);
        return deleteCount == null ? 0 : deleteCount;
    }

    // ============================ String 操作 ============================

    /**
     * 普通缓存获取
     */
    public String get(String key) {
        return key == null ? null : stringOps().get(key);
    }

    /**
     * 普通缓存放入
     */
    public void set(String key, String value) {
        if (key == null) {
            return;
        }
        stringOps().set(key, value);
    }

    /**
     * 普通缓存放入并设置时间
     */
    public void set(String key, String value, long second) {
        if (key == null) {
            return;
        }
        stringOps().set(key, value, second, TimeUnit.SECONDS);
    }

    /**
     * 普通缓存放入并设置时间
     */
    public void set(String key, String value, long timeout, TimeUnit unit) {
        if (key == null) {
            return;
        }
        stringOps().set(key, value, timeout, unit);
    }

    /**
     * 仅在 key 不存在时设置缓存
     */
    public boolean setIfAbsent(String key, String value) {
        return Boolean.TRUE.equals(stringOps().setIfAbsent(key, value));
    }

    /**
     * 仅在 key 不存在时设置缓存并设置时间
     */
    public boolean setIfAbsent(String key, String value, long timeout, TimeUnit unit) {
        return Boolean.TRUE.equals(stringOps().setIfAbsent(key, value, timeout, unit));
    }

    /**
     * 递增
     */
    public long increment(String key, long delta) {
        Long value = stringOps().increment(key, delta);
        return value == null ? 0 : value;
    }

    /**
     * 递减
     */
    public long decrement(String key, long delta) {
        Long value = stringOps().decrement(key, delta);
        return value == null ? 0 : value;
    }

    /**
     * 简易分布式锁：SETNX 并设置过期时间（毫秒）
     * <p>
     * 注意：该锁不带持有者标识，适合短时防并发；需要可重入、续期或安全释放时请使用 RedissonService。
     */
    public boolean getLock(String key, long expireMillis) {
        return Boolean.TRUE.equals(stringOps().setIfAbsent(key, String.valueOf(System.currentTimeMillis()), expireMillis, TimeUnit.MILLISECONDS));
    }

    /**
     * 释放简易分布式锁
     */
    public void unLock(String key) {
        stringRedisTemplate.delete(key);
    }

    // ============================ 对象操作 ============================

    /**
     * 缓存对象（Jackson JSON 序列化）
     */
    public void set(Object key, Object value) {
        if (key == null) {
            return;
        }
        redisTemplate.opsForValue().set(key.toString(), value);
    }

    /**
     * 缓存对象并设置过期时间
     */
    public void set(Object key, Object value, long second) {
        if (key == null) {
            return;
        }
        if (second > 0) {
            redisTemplate.opsForValue().set(key.toString(), value, second, TimeUnit.SECONDS);
        } else {
            redisTemplate.opsForValue().set(key.toString(), value);
        }
    }

    /**
     * 获取缓存对象
     * <p>
     * 兼容升级前通过 StringRedisTemplate + FastJSON 写入的历史缓存。
     */
    public <T> T getObject(String key, Class<T> clazz) {
        if (key == null || clazz == null) {
            return null;
        }
        Object value = null;
        try {
            value = redisTemplate.opsForValue().get(key);
        } catch (Exception e) {
            log.debug("读取对象缓存失败，尝试按历史字符串格式读取, key={}, 原因={}", key, e.getMessage());
        }
        if (value != null) {
            if (clazz.isInstance(value)) {
                return clazz.cast(value);
            }
            return JSON.parseObject(JSON.toJSONString(value), clazz);
        }
        // 兼容历史数据：FastJSON 字符串
        String legacyValue = stringOps().get(key);
        return legacyValue == null ? null : JSON.parseObject(legacyValue, clazz);
    }

    // ============================ Hash 操作 ============================

    /**
     * Hash 放入
     */
    public void hSet(String key, String hashKey, Object value) {
        redisTemplate.opsForHash().put(key, hashKey, value);
    }

    /**
     * Hash 获取
     */
    public Object hGet(String key, String hashKey) {
        return redisTemplate.opsForHash().get(key, hashKey);
    }

    /**
     * Hash 获取全部
     */
    public Map<Object, Object> hGetAll(String key) {
        return redisTemplate.opsForHash().entries(key);
    }

    /**
     * Hash 是否存在字段
     */
    public boolean hHasKey(String key, String hashKey) {
        return Boolean.TRUE.equals(redisTemplate.opsForHash().hasKey(key, hashKey));
    }

    /**
     * Hash 删除字段
     */
    public long hDelete(String key, Object... hashKeys) {
        Long count = redisTemplate.opsForHash().delete(key, hashKeys);
        return count == null ? 0 : count;
    }

    /**
     * 旧方法别名：Hash 放入
     */
    public void mset(String key, String hashKey, Object value) {
        hSet(key, hashKey, value);
    }

    /**
     * 旧方法别名：Hash 获取
     */
    public Object mget(String key, String hashKey) {
        return hGet(key, hashKey);
    }

    // ============================ List 操作 ============================

    /**
     * List 右侧入队
     */
    public Long listRightPush(String key, Object value) {
        return redisTemplate.opsForList().rightPush(key, value);
    }

    /**
     * List 左侧入队
     */
    public Long listLeftPush(String key, Object value) {
        return redisTemplate.opsForList().leftPush(key, value);
    }

    /**
     * List 左侧出队
     */
    public Object listLeftPop(String key) {
        return redisTemplate.opsForList().leftPop(key);
    }

    /**
     * List 右侧出队
     */
    public Object listRightPop(String key) {
        return redisTemplate.opsForList().rightPop(key);
    }

    /**
     * List 范围查询
     */
    public List<Object> listRange(String key, long start, long end) {
        return redisTemplate.opsForList().range(key, start, end);
    }

    /**
     * List 长度
     */
    public Long listSize(String key) {
        return redisTemplate.opsForList().size(key);
    }

    // ============================ Set 操作 ============================

    /**
     * Set 添加元素
     */
    public Long setAdd(String key, Object... values) {
        return redisTemplate.opsForSet().add(key, values);
    }

    /**
     * Set 获取所有元素
     */
    public Set<Object> setMembers(String key) {
        return redisTemplate.opsForSet().members(key);
    }

    /**
     * Set 判断是否包含元素
     */
    public boolean setIsMember(String key, Object value) {
        return Boolean.TRUE.equals(redisTemplate.opsForSet().isMember(key, value));
    }

    /**
     * Set 移除元素
     */
    public Long setRemove(String key, Object... values) {
        return redisTemplate.opsForSet().remove(key, values);
    }

    /**
     * Set 大小
     */
    public Long setSize(String key) {
        return redisTemplate.opsForSet().size(key);
    }

    // ============================ ZSet 操作 ============================

    /**
     * ZSet 添加元素
     */
    public boolean zSetAdd(String key, Object value, double score) {
        return Boolean.TRUE.equals(redisTemplate.opsForZSet().add(key, value, score));
    }

    /**
     * ZSet 按分数升序范围查询
     */
    public Set<Object> zSetRange(String key, long start, long end) {
        return redisTemplate.opsForZSet().range(key, start, end);
    }

    /**
     * ZSet 按分数降序范围查询
     */
    public Set<Object> zSetReverseRange(String key, long start, long end) {
        return redisTemplate.opsForZSet().reverseRange(key, start, end);
    }

    /**
     * ZSet 获取分数
     */
    public Double zSetScore(String key, Object value) {
        return redisTemplate.opsForZSet().score(key, value);
    }

    /**
     * ZSet 移除元素
     */
    public Long zSetRemove(String key, Object... values) {
        return redisTemplate.opsForZSet().remove(key, values);
    }

    /**
     * ZSet 大小
     */
    public Long zSetSize(String key) {
        return redisTemplate.opsForZSet().zCard(key);
    }

}
