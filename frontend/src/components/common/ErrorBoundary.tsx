import { Component, ErrorInfo, ReactNode } from 'react';

interface Props {
  children: ReactNode;
}

interface State {
  hasError: boolean;
  message: string;
}

export class ErrorBoundary extends Component<Props, State> {
  public state: State = { hasError: false, message: '' };

  public static getDerivedStateFromError(error: Error): State {
    return { hasError: true, message: error.message };
  }

  public componentDidCatch(error: Error, errorInfo: ErrorInfo) {
    console.error('Uncaught UI error:', error, errorInfo);
  }

  public render() {
    if (this.state.hasError) {
      return (
        <div className="min-h-screen bg-[#FAFAFA] flex items-center justify-center p-6">
          <div className="max-w-md w-full bg-white border border-divider rounded p-6 space-y-4">
            <h1 className="text-lg font-semibold text-[#0A0A0A] tracking-tight">
              Application Rendering Error
            </h1>
            <p className="text-xs text-neutral-600 font-mono bg-neutral-50 p-3 rounded border border-divider">
              {this.state.message || 'An unexpected client error occurred.'}
            </p>
            <button
              type="button"
              onClick={() => window.location.reload()}
              className="bg-brand hover:bg-brand-hover text-white text-xs font-medium px-4 py-2 rounded transition-colors duration-150"
            >
              Reload Application
            </button>
          </div>
        </div>
      );
    }

    return this.props.children;
  }
}
