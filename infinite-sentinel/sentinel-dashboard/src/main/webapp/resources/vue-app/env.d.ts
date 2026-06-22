/// <reference types="vite/client" />

declare module '*.vue' {
  import type { DefineComponent } from 'vue'
  const component: DefineComponent<{}, {}, any>
  export default component
}

declare module 'vue-clipboard3' {
  const useClipboard: () => {
    toClipboard: (text: string) => Promise<void>
  }
  export default useClipboard
}

declare module 'nprogress' {
  const NProgress: {
    start(): void
    done(): void
    configure(options: { showSpinner?: boolean }): void
  }
  export default NProgress
}
