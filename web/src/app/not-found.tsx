import Link from "next/link";

export default function NotFound() {
  return (
    <main className="home-container about-page">
      <h1>הדף לא נמצא</h1>
      <p>אולי הכתובת השתנתה. כל המשחקים מחכים בדף הבית.</p>
      <p>
        <Link href="/" className="chip-btn">
          למשחקים
        </Link>
      </p>
    </main>
  );
}
