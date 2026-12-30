import React from 'react';
import { Link } from 'react-router-dom';
import { ReceiptText } from 'lucide-react';

export function BrandLogo({ dark = false }: { dark?: boolean }) {
  return (
    <Link to="/" className="inline-flex items-center gap-2.5 focus:outline-none">
      <span className="flex h-8 w-8 items-center justify-center rounded-lg bg-blue-600 text-white shadow-sm">
        <ReceiptText className="h-4.5 w-4.5" />
      </span>
      <span
        className={`text-lg font-bold tracking-tight ${
          dark ? 'text-white' : 'text-slate-900 dark:text-white'
        }`}
      >
        Due<span className="text-blue-500">Ping</span>
      </span>
    </Link>
  );
}
