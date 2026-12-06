import { notFound } from "next/navigation";

// The bare address does not exist: the dashboard is only at /AdminLogin/<secret>.
export default function AdminRoot() {
  notFound();
}
