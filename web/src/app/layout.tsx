import type { Metadata } from 'next';
import './globals.css';

export const metadata: Metadata = {
  title: 'BioAsiste - Panel de Control de Asistencia',
  description: 'Plataforma administrativa y de supervisión para el sistema de control de asistencia BioAsiste.',
};

export default function RootLayout({
  children,
}: {
  children: React.ReactNode;
}) {
  return (
    <html lang="es">
      <body className="bg-slate-50 text-slate-900 antialiased min-h-screen">
        {children}
      </body>
    </html>
  );
}
