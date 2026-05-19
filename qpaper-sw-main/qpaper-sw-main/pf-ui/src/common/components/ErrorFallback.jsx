import { Button } from 'primereact/button';
import { Card } from 'primereact/card';

export const ErrorFallback = ({ error, resetErrorBoundary }) => {
  return (
    <div className="flex align-items-center justify-content-center min-h-screen p-4">
      <Card className="max-w-30rem w-full">
        <div className="text-center">
          <i className="pi pi-exclamation-triangle text-6xl text-red-500 mb-4"></i>
          <h2 className="text-2xl font-bold mb-3">Something went wrong</h2>
          <p className="text-600 mb-4">
            We're sorry, but something unexpected happened. Please try refreshing the page.
          </p>
          {error && (
            <details className="text-left mb-4">
              <summary className="cursor-pointer text-sm text-500 mb-2">Error details</summary>
              <pre className="text-xs bg-gray-100 p-2 border-round overflow-auto">
                {error.message}
              </pre>
            </details>
          )}
          <div className="flex gap-2 justify-content-center">
            <Button
              label="Try again"
              icon="pi pi-refresh"
              onClick={resetErrorBoundary}
              className="p-button-primary"
            />
            <Button
              label="Reload page"
              icon="pi pi-replay"
              onClick={() => window.location.reload()}
              className="p-button-outlined"
            />
          </div>
        </div>
      </Card>
    </div>
  );
};

