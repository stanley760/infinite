import { get } from './request'

export const versionApi = {
  /** Get Sentinel version info */
  getVersion() {
    return get<string>('/version')
  },
}
