import { createContext, useCallback, useContext, useEffect, useRef, useState, type ReactNode } from 'react';
import { Loading } from 'animal-island-ui';

type Stage = 'idle' | 'showing' | 'closing';

interface IslandLoadingContextValue {
  /** 播放小岛过场：展示 showMs 毫秒后光圈收合，收合完成后 resolve */
  play: (showMs?: number) => Promise<void>;
}

const IslandLoadingContext = createContext<IslandLoadingContextValue | null>(null);

/** 光圈收合的保守等待时长（Loading 内部按视口对角线动态计算，通常 < 1s） */
const CLOSE_MS = 900;

/**
 * 全屏小岛过场动画（动物之森式黑幕 + 光圈收合）。
 * 挂载在应用根级：登录提交后路由立刻切换，动画必须跨越路由切换存活，
 * 才能覆盖在后台页面之上播放、并在收合时"揭示"新页面。
 */
export function IslandLoadingProvider({ children }: { children: ReactNode }) {
  const [stage, setStage] = useState<Stage>('idle');
  const resolveRef = useRef<(() => void) | null>(null);
  const showMsRef = useRef(2000);

  useEffect(() => {
    if (stage === 'showing') {
      const timer = setTimeout(() => setStage('closing'), showMsRef.current);
      return () => clearTimeout(timer);
    }
    if (stage === 'closing') {
      const timer = setTimeout(() => {
        setStage('idle');
        resolveRef.current?.();
        resolveRef.current = null;
      }, CLOSE_MS);
      return () => clearTimeout(timer);
    }
  }, [stage]);

  const play = useCallback(
    (showMs = 2000) => {
      if (stage !== 'idle') return Promise.resolve();
      showMsRef.current = showMs;
      return new Promise<void>((resolve) => {
        resolveRef.current = resolve;
        setStage('showing');
      });
    },
    [stage],
  );

  return (
    <IslandLoadingContext.Provider value={{ play }}>
      {children}
      {stage !== 'idle' ? (
        <div className="island-loading-overlay">
          <Loading active={stage === 'showing'} />
        </div>
      ) : null}
    </IslandLoadingContext.Provider>
  );
}

export function useIslandLoading(): IslandLoadingContextValue {
  const ctx = useContext(IslandLoadingContext);
  if (!ctx) throw new Error('useIslandLoading 必须在 <IslandLoadingProvider> 内使用');
  return ctx;
}
