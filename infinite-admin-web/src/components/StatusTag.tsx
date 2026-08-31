import { Tag } from 'animal-island-ui';

interface StatusTagProps {
  status: number;
  /** 状态含义映射，默认 0-禁用 1-启用 */
  meanings?: Record<number, string>;
}

const DEFAULT_MEANINGS: Record<number, string> = {
  0: '禁用',
  1: '启用',
  2: '锁定',
};

export default function StatusTag({ status, meanings = DEFAULT_MEANINGS }: StatusTagProps) {
  const text = meanings[status] ?? `未知(${status})`;
  if (status === 1) {
    return <Tag color="app-green" variant="soft">{text}</Tag>;
  }
  if (status === 2) {
    return <Tag color="app-orange" variant="soft">{text}</Tag>;
  }
  return <Tag color="app-red" variant="soft">{text}</Tag>;
}
