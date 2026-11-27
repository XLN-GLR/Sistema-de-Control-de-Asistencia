import { createBrowserClient } from '@supabase/ssr';

/**
 * Cliente de Supabase para Client Components en el navegador.
 * Si las variables de entorno aún no están configuradas, opera en modo de contingencia (fallback).
 */
export function createClient() {
  const supabaseUrl = process.env.NEXT_PUBLIC_SUPABASE_URL || 'https://placeholder.supabase.co';
  const supabaseAnonKey = process.env.NEXT_PUBLIC_SUPABASE_ANON_KEY || 'placeholder-anon-key';

  return createBrowserClient(supabaseUrl, supabaseAnonKey);
}
