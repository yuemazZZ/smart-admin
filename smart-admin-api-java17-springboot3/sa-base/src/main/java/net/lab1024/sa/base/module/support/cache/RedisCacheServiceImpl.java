package net.lab1024.sa.base.module.support.cache;

import cn.hutool.core.util.StrUtil;
import com.google.common.collect.Lists;
import jakarta.annotation.Resource;
import net.lab1024.sa.base.config.CacheConfig;
import net.lab1024.sa.base.constant.ReloadConst;
import net.lab1024.sa.base.module.support.reload.core.annoation.SmartReload;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * redis 缓存实现
 *
 * @author zhoumingfa
 * @date 2025/3/28
 */
public class RedisCacheServiceImpl implements CacheService {

    @Resource
    private CacheManager cacheManager;

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    /**
     * 获取所有缓存名称
     */
    @Override
    public List<String> cacheNames() {
        return Lists.newArrayList(cacheManager.getCacheNames());
    }

    /**
     * 某个缓存下的所有 key
     */
    @Override
    public List<String> cacheKey(String cacheName) {
        Cache cache = cacheManager.getCache(cacheName);
        if (cache == null) {
            return Lists.newArrayList();
        }
        String cleanCacheName = StrUtil.subBefore(cacheName, "#", false);
        String pattern = CacheConfig.REDIS_CACHE_PREFIX + ":" + cleanCacheName + ":*";
        List<String> resultList = new ArrayList<>();
        ScanOptions options = ScanOptions.scanOptions().match(pattern).count(1000).build();
        try (Cursor<String> cursor = stringRedisTemplate.scan(options)) {
            while (cursor.hasNext()) {
                String redisKey = cursor.next();
                resultList.add(redisKey.substring(redisKey.lastIndexOf(":") + 1));
            }
        }
        return resultList;
    }

    /**
     * 移除某个 key
     */
    @Override
    public void removeCache(String cacheName) {
        Cache cache = cacheManager.getCache(cacheName);
        if (cache != null) {
            cache.clear();
        }
    }

    @SmartReload(ReloadConst.CACHE_SERVICE)
    public void clearAllCache() {
        Collection<String> cacheNames = cacheManager.getCacheNames();
        for (String name : cacheNames) {
            Cache cache = cacheManager.getCache(name);
            if (cache != null) {
                cache.clear();
            }
        }
    }
}
