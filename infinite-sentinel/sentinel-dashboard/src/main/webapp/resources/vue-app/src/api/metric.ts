import { get } from './request'

export interface MetricData {
  timestamp: number
  passQps: number
  blockQps: number
  successQps: number
  exception: number
  rt: number
  count: number
}

export interface MetricResourceData {
  resource: string
  data: MetricData[]
  shortData: MetricData[]
}

export interface MetricPageData {
  metric: Record<string, MetricData[]>
  totalPage: number
  pageSize: number
  totalCount: number
}

export const metricApi = {
  /** Query top resource metrics (paginated) */
  queryTopResource(params: {
    app: string
    pageIndex: number
    pageSize: number
    desc: boolean
    searchKey?: string
    startTime?: number
    endTime?: number
  }) {
    return get<MetricPageData>('/metric/queryTopResourceMetric.json', params)
  },

  /** Query metrics by app and resource */
  queryByAppAndResource(params: {
    app: string
    identity?: string
    ip?: string
    port?: string
    startTime?: number
    endTime?: number
  }) {
    return get<MetricData[]>('/metric/queryByAppAndResource.json', params)
  },
}
