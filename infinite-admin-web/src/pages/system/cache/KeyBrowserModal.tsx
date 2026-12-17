import { useCallback, useEffect, useState } from 'react';
import { Button, Input, Modal, Notification, Table, Tag, type TableColumn } from 'animal-island-ui';
import { ApiError } from '@/api/request';
import { browseCacheKeys, previewCacheValue } from '@/api/cache';
import type { CacheInstanceItem, CacheKeyItem, CacheValuePreview } from '@/types/api';
import { formatBytes, formatTtl } from './format';

interface Props {
  instance: CacheInstanceItem | null;
  open: boolean;
  onClose: () => void;
}

const PAGE_LIMIT = 50;

/** Key 只读浏览器：SCAN 游标分页 + 值预览（后端脱敏 + 审计） */
export default function KeyBrowserModal({ instance, open, onClose }: Props) {
  const [pattern, setPattern] = useState('');
  const [rows, setRows] = useState<CacheKeyItem[]>([]);
  const [nextCursor, setNextCursor] = useState<string | undefined>();
  const [hasMore, setHasMore] = useState(false);
  // 游标栈：支持上一页（SCAN 游标不可逆，用栈回放）
  const [cursorStack, setCursorStack] = useState<(string | undefined)[]>([]);
  const [currentCursor, setCurrentCursor] = useState<string | undefined>();
  const [loading, setLoading] = useState(false);

  const [preview, setPreview] = useState<CacheValuePreview | null>(null);
  const [previewOpen, setPreviewOpen] = useState(false);
  const [previewLoading, setPreviewLoading] = useState(false);

  const load = useCallback(
    async (cursor?: string, searchPattern?: string) => {
      if (!instance) return;
      setLoading(true);
      try {
        const result = await browseCacheKeys({
          instanceId: instance.id,
          pattern: searchPattern ?? pattern,
          cursor,
          limit: PAGE_LIMIT,
        });
        setRows(result.keys ?? []);
        setNextCursor(result.nextCursor);
        setHasMore(result.hasMore);
        setCurrentCursor(cursor);
      } catch (e) {
        Notification.error({
          message: 'Key 浏览失败',
          description: e instanceof ApiError ? e.message : '未知错误',
        });
      } finally {
        setLoading(false);
      }
    },
    [instance, pattern],
  );

  useEffect(() => {
    if (open && instance) {
      setPattern('');
      setRows([]);
      setCursorStack([]);
      setNextCursor(undefined);
      setHasMore(false);
      load(undefined, '');
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [open, instance]);

  const onSearch = () => {
    setCursorStack([]);
    load(undefined, pattern);
  };

  const onNext = () => {
    if (!hasMore || !nextCursor) return;
    setCursorStack((s) => [...s, currentCursor]);
    load(nextCursor);
  };

  const onPrev = () => {
    if (!cursorStack.length) return;
    const prev = cursorStack[cursorStack.length - 1];
    setCursorStack((s) => s.slice(0, -1));
    load(prev);
  };

  const onPreview = async (key: string) => {
    if (!instance) return;
    setPreviewOpen(true);
    setPreviewLoading(true);
    setPreview(null);
    try {
      setPreview(await previewCacheValue(instance.id, key));
    } catch (e) {
      Notification.error({
        message: '值预览失败',
        description: e instanceof ApiError ? e.message : '未知错误',
      });
      setPreviewOpen(false);
    } finally {
      setPreviewLoading(false);
    }
  };

  const columns: TableColumn<CacheKeyItem>[] = [
    { title: 'Key', dataIndex: 'key' },
    {
      title: 'TTL',
      width: 110,
      render: (_: unknown, record: CacheKeyItem) => formatTtl(record.ttlMillis),
    },
    {
      title: '大小',
      width: 90,
      render: (_: unknown, record: CacheKeyItem) => formatBytes(record.sizeBytes),
    },
    {
      title: '操作',
      width: 80,
      render: (_: unknown, record: CacheKeyItem) => (
        <Button size="small" onClick={() => onPreview(record.key)}>
          预览
        </Button>
      ),
    },
  ];

  return (
    <>
      <Modal
        open={open}
        typewriter={false}
        title={instance ? `Key 浏览 · ${instance.appName} / ${instance.groupName}/${instance.cacheName}` : 'Key 浏览'}
        width={860}
        footer={null}
        onClose={onClose}
      >
        <div style={{ fontSize: 12, color: '#666666', marginBottom: 8 }}>
          只读浏览 · 匹配段作用于实例前缀 <Tag size="small">{instance?.keyPrefix ?? '(本地缓存)'}</Tag> 之内 · 单页 {PAGE_LIMIT} 条
        </div>
        <div style={{ display: 'flex', gap: 8, marginBottom: 12 }}>
          <Input
            value={pattern}
            onChange={(e) => setPattern(e.target.value)}
            placeholder="key 匹配段，支持 * 通配，如 user:*（留空为前缀下全量）"
          />
          <Button type="primary" onClick={onSearch}>
            查询
          </Button>
        </div>
        <Table
          columns={columns as unknown as TableColumn[]}
          dataSource={rows as unknown as Record<string, unknown>[]}
          rowKey="key"
          loading={loading}
          scroll={{ x: 700 }}
          emptyText="无匹配 key"
        />
        <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 8, marginTop: 12 }}>
          <Button size="small" disabled={!cursorStack.length || loading} onClick={onPrev}>
            上一页
          </Button>
          <Button size="small" disabled={!hasMore || loading} onClick={onNext}>
            下一页
          </Button>
        </div>
      </Modal>

      <Modal
        open={previewOpen}
        typewriter={false}
        title="值预览（已脱敏）"
        width={640}
        footer={null}
        onClose={() => setPreviewOpen(false)}
      >
        {previewLoading ? (
          <div style={{ color: '#666666', fontSize: 13 }}>加载中…</div>
        ) : preview ? (
          <div>
            <div style={{ fontSize: 12, color: '#666666', marginBottom: 8, wordBreak: 'break-all' }}>
              {preview.key} · TTL {formatTtl(preview.ttlMillis)} · 大小 {formatBytes(preview.sizeBytes)}
              {preview.truncated ? ' · 已截断' : ''}
            </div>
            {!preview.exists ? (
              <div style={{ fontSize: 13 }}>key 不存在（可能已过期）</div>
            ) : preview.previewable ? (
              <pre
                style={{
                  maxHeight: 400,
                  overflow: 'auto',
                  background: '#f9f9f9',
                  border: '1px solid #e7e7e7',
                  borderRadius: 8,
                  padding: 12,
                  fontSize: 12,
                  whiteSpace: 'pre-wrap',
                  wordBreak: 'break-all',
                }}
              >
                {preview.valueJson}
              </pre>
            ) : (
              <div style={{ fontSize: 13 }}>{preview.message ?? '该值不可预览'}</div>
            )}
            {preview.message && preview.previewable && (
              <div style={{ fontSize: 12, color: '#666666', marginTop: 6 }}>{preview.message}</div>
            )}
          </div>
        ) : null}
      </Modal>
    </>
  );
}
