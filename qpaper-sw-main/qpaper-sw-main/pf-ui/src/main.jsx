import React from 'react';
import ReactDOM from 'react-dom/client';
import { RouterProvider } from 'react-router-dom';
import { ErrorBoundary } from 'react-error-boundary';
import { PrimeReactProvider } from 'primereact/api';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'; 

import { router } from './common/router/router';
import { ErrorFallback } from '@/common/components/ErrorFallback';
import { AppInitializer } from '@/common/components/AppInitializer';

// PrimeReact CSS
import 'primereact/resources/themes/lara-light-indigo/theme.css';
import 'primereact/resources/primereact.min.css';
import 'primeicons/primeicons.css';
import 'primeflex/primeflex.css';

// Global styles
import './common/styles/global.scss';
import '@/common/styles/override.scss';
import { TooltipProvider } from '@/common/components/tooltip/TooltipProvider';

// 2. Create a client instance
const queryClient = new QueryClient({
    defaultOptions: {
        queries: {
            refetchOnWindowFocus: false, // Optional: Good default for many apps
            retry: 1, // Optional: Limits retries on failure
        },
    },
});

ReactDOM.createRoot(document.getElementById('root')).render(
  <React.StrictMode>
    <ErrorBoundary FallbackComponent={ErrorFallback}>
      {/* 3. Wrap your application with the QueryClientProvider */}
      <QueryClientProvider client={queryClient}> 
        <PrimeReactProvider value={{ ripple: true }}>
          <TooltipProvider>
            <AppInitializer />
            <RouterProvider router={router} future={{ v7_startTransition: true }} />
          </TooltipProvider>
        </PrimeReactProvider>
      </QueryClientProvider>
    </ErrorBoundary>
  </React.StrictMode>
);