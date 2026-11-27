import { redirect } from 'next/navigation';

export default function HomePage() {
  // Redirige al login o al dashboard
  redirect('/login');
}
