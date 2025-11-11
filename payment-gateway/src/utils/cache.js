const redis = require('redis');
const logger = require('./logger');

const client = redis.createClient({
  url: process.env.REDIS_URL
});

client.on('error', (err) => logger.error('Redis error:', err));
client.on('connect', () => logger.info('Redis connected'));

(async () => {
  await client.connect();
})();

async function cacheGet(key) {
  try {
    return await client.get(key);
  } catch (error) {
    logger.error('Cache get error:', error);
    return null;
  }
}

async function cacheSet(key, value, ttl = 3600) {
  try {
    await client.setEx(key, ttl, value);
  } catch (error) {
    logger.error('Cache set error:', error);
  }
}

async function cacheDel(key) {
  try {
    await client.del(key);
  } catch (error) {
    logger.error('Cache delete error:', error);
  }
}

module.exports = { cacheGet, cacheSet, cacheDel, client };
