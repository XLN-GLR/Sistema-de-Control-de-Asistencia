import { createClient } from '@/lib/supabase/server';
import { logout } from '@/app/(auth)/actions';
import { Fingerprint, Users, Clock, AlertTriangle, LogOut } from 'lucide-react';

export default async function DashboardPage() {
  const supabase = createClient();
  const { data: { user } } = await supabase.auth.getUser();

  return (
    <div className="min-h-screen bg-slate-50 flex flex-col">
      {/* Barra de navegación superior */}
      <header className="bg-white border-b border-slate-200 sticky top-0 z-10">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 h-16 flex items-center justify-between">
          <div className="flex items-center gap-3">
            <div className="w-9 h-9 rounded-lg bg-blue-900 text-white flex items-center justify-center">
              <Fingerprint className="w-5 h-5" />
            </div>
            <div>
              <span className="font-bold text-slate-900 text-lg">BioAsiste</span>
              <span className="text-xs text-slate-600 block">Panel de Administración</span>
            </div>
          </div>

          <div className="flex items-center gap-4">
            <span className="text-sm text-slate-600 hidden sm:inline">
              {user?.email || 'Administrador'}
            </span>
            <form action={logout}>
              <button
                type="submit"
                className="inline-flex items-center gap-1.5 px-3 py-1.5 text-sm text-slate-700 hover:text-red-600 hover:bg-slate-100 rounded-md transition-colors"
              >
                <LogOut className="w-4 h-4" />
                <span>Salir</span>
              </button>
            </form>
          </div>
        </div>
      </header>

      {/* Contenido Principal */}
      <main className="flex-1 max-w-7xl w-full mx-auto px-4 sm:px-6 lg:px-8 py-8">
        
        {/* Título de bienvenida y métricas clave */}
        <div className="mb-8">
          <h2 className="text-2xl font-bold text-slate-900">Monitoreo de Asistencia</h2>
          <p className="text-sm text-slate-600 mt-1">
            Resumen en tiempo real de registros biométricos del personal.
          </p>
        </div>

        {/* Tarjetas KPI (Métricas Clave según DESIGN.md) */}
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4 mb-8">
          <div className="bg-white p-5 rounded-xl border border-slate-200 shadow-sm flex items-center gap-4">
            <div className="w-12 h-12 rounded-lg bg-blue-50 text-blue-900 flex items-center justify-center">
              <Users className="w-6 h-6" />
            </div>
            <div>
              <p className="text-xs font-medium text-slate-600 uppercase tracking-wider">Empleados Activos</p>
              <p className="text-2xl font-bold text-slate-900 mt-0.5">--</p>
            </div>
          </div>

          <div className="bg-white p-5 rounded-xl border border-slate-200 shadow-sm flex items-center gap-4">
            <div className="w-12 h-12 rounded-lg bg-emerald-50 text-emerald-600 flex items-center justify-center">
              <Clock className="w-6 h-6" />
            </div>
            <div>
              <p className="text-xs font-medium text-slate-600 uppercase tracking-wider">Marcaciones Hoy</p>
              <p className="text-2xl font-bold text-slate-900 mt-0.5">--</p>
            </div>
          </div>

          <div className="bg-white p-5 rounded-xl border border-slate-200 shadow-sm flex items-center gap-4">
            <div className="w-12 h-12 rounded-lg bg-amber-50 text-amber-600 flex items-center justify-center">
              <AlertTriangle className="w-6 h-6" />
            </div>
            <div>
              <p className="text-xs font-medium text-slate-600 uppercase tracking-wider">Atrasos Detectados</p>
              <p className="text-2xl font-bold text-slate-900 mt-0.5">--</p>
            </div>
          </div>

          <div className="bg-white p-5 rounded-xl border border-slate-200 shadow-sm flex items-center gap-4">
            <div className="w-12 h-12 rounded-lg bg-slate-100 text-slate-600 flex items-center justify-center">
              <Fingerprint className="w-6 h-6" />
            </div>
            <div>
              <p className="text-xs font-medium text-slate-600 uppercase tracking-wider">Dispositivos Vinculados</p>
              <p className="text-2xl font-bold text-slate-900 mt-0.5">--</p>
            </div>
          </div>
        </div>

        {/* Tabla inicial de marcaciones recientes */}
        <div className="bg-white rounded-xl border border-slate-200 shadow-sm overflow-hidden">
          <div className="p-5 border-b border-slate-100 flex items-center justify-between">
            <h3 className="font-semibold text-slate-900">Marcaciones Recientes</h3>
            <span className="text-xs text-slate-600">Sincronización en tiempo real</span>
          </div>
          
          <div className="p-8 text-center text-slate-500">
            <div className="inline-flex items-center justify-center w-12 h-12 rounded-full bg-slate-50 text-slate-400 mb-3">
              <Clock className="w-6 h-6" />
            </div>
            <p className="text-sm font-medium text-slate-700">No hay eventos sincronizados aún</p>
            <p className="text-xs text-slate-600 mt-1 max-w-sm mx-auto">
              Las marcaciones de entrada y salida realizadas desde la aplicación móvil BioAsiste aparecerán automáticamente aquí.
            </p>
          </div>
        </div>

      </main>
    </div>
  );
}
