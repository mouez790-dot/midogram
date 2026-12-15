import React from 'react';
import { AlertTriangle, RotateCcw } from 'lucide-react';

interface State {
  hasError: boolean;
  message: string;
}

export class ErrorBoundary extends React.Component<
  { children: React.ReactNode },
  State
> {
  constructor(props: { children: React.ReactNode }) {
    super(props);
    this.state = { hasError: false, message: '' };
  }

  static getDerivedStateFromError(error: Error): State {
    let message = 'حدث خطأ غير متوقع في التطبيق.';
    try {
      const parsed = JSON.parse(error.message);
      if (parsed?.error) {
        if (String(parsed.error).toLowerCase().includes('permission')) {
          message = 'ليس لديك صلاحية تنفيذ هذا الإجراء في قاعدة البيانات.';
        } else {
          message = String(parsed.error);
        }
      }
    } catch {
      if (error.message) message = error.message;
    }
    return { hasError: true, message };
  }

  componentDidCatch(error: Error, info: React.ErrorInfo): void {
    console.error('ErrorBoundary caught:', error, info);
  }

  render() {
    if (this.state.hasError) {
      return (
        <div
          dir="rtl"
          className="min-h-screen flex items-center justify-center bg-white dark:bg-black text-[#111111] dark:text-[#F5F5F5] p-6"
        >
          <div className="max-w-md w-full rounded-2xl border border-[#DBDBDB] dark:border-[#262626] bg-[#F5F5F5] dark:bg-[#121212] p-6 text-center space-y-4">
            <div className="mx-auto w-14 h-14 rounded-full bg-[#FF3040]/15 text-[#FF3040] flex items-center justify-center">
              <AlertTriangle className="w-7 h-7" />
            </div>
            <h2 className="text-xl font-bold">تعذر إكمال العملية</h2>
            <p className="text-sm text-[#737373] dark:text-[#A8A8A8] break-words">
              {this.state.message}
            </p>
            <button
              type="button"
              onClick={() => this.setState({ hasError: false, message: '' })}
              className="inline-flex items-center justify-center gap-2 px-5 py-2.5 rounded-xl bg-[#0095F6] text-white font-bold text-sm hover:opacity-90 transition cursor-pointer"
            >
              <RotateCcw className="w-4 h-4" />
              <span>إعادة المحاولة</span>
            </button>
          </div>
        </div>
      );
    }
    return this.props.children;
  }
}
