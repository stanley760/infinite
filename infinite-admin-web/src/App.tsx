import { BrowserRouter } from 'react-router-dom';
import { Cursor } from 'animal-island-ui';
import { AuthProvider } from './store/auth';
import { IslandLoadingProvider } from './components/IslandLoading';
import AppRoutes from './router';

export default function App() {
  return (
    <AuthProvider>
      <IslandLoadingProvider>
        <BrowserRouter>
          <Cursor forceAll={false}>
            <AppRoutes />
          </Cursor>
        </BrowserRouter>
      </IslandLoadingProvider>
    </AuthProvider>
  );
}
