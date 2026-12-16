import React from 'react';
import ReactDOM from 'react-dom/client';
import './index.css';
import { ErrorBoundary } from './components/ErrorBoundary';
import { SocialProvider } from './context/SocialContext';
import App from './App';
import { applyCachedAppIcon } from './services/appIcon';

applyCachedAppIcon();

ReactDOM.createRoot(document.getElementById('root')!).render(
  <React.StrictMode>
    <ErrorBoundary>
      <SocialProvider>
        <App />
      </SocialProvider>
    </ErrorBoundary>
  </React.StrictMode>
);
