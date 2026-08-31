import { BrowserRouter } from 'react-router-dom';
import { Cursor } from 'animal-island-ui';
import { AuthProvider } from './store/auth';
import AppRoutes from './router';

export default function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <Cursor forceAll={false}>
          <AppRoutes />
        </Cursor>
      </BrowserRouter>
    </AuthProvider>
  );
}
