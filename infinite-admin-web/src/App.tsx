import { BrowserRouter } from 'react-router-dom';
import { Cursor } from 'animal-island-ui';
import { AuthProvider } from './store/auth';
import { TenantProvider } from './store/tenant';
import { IslandLoadingProvider } from './components/IslandLoading';
import AppRoutes from './router';

export default function App() {
  return (
    <TenantProvider>
      <AuthProvider>
        <IslandLoadingProvider>
          <BrowserRouter>
            <Cursor forceAll={false}>
              <AppRoutes />
            </Cursor>
          </BrowserRouter>
        </IslandLoadingProvider>
      </AuthProvider>
    </TenantProvider>
  );
}
