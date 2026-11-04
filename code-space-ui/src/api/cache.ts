/**
 * 运维监控接口
 */

import { request } from '@/utils/request'
import type { AxiosResponse } from 'axios'
import type { ApiResult } from '@/types/api'

/** Redis INFO 字段（后端直接透传 Redis 原始 key） */
export interface RedisInfo {
  redis_version?: string
  redis_mode?: string
  uptime_in_seconds?: string | number
  tcp_port?: string | number
  connected_clients?: string | number
  role?: string
  used_memory_human?: string
  used_memory_peak_human?: string
  os?: string
  total_connections_received?: string | number
  total_commands_processed?: string | number
  instantaneous_ops_per_sec?: string | number
  [key: string]: unknown
}

/** 命令调用统计（用于图表） */
export interface CommandStat {
  name: string
  value: string
}

/** 后端 /monitor/cache 的返回体 */
export interface CacheMonitorResult {
  info: RedisInfo
  dbSize: number
  commandStats: CommandStat[]
}

/** Redis 缓存监控信息（需管理员权限） */
export const getCacheInfo = (): Promise<AxiosResponse<ApiResult<CacheMonitorResult>>> => request.get('/monitor/cache')
