import { StudioShell } from "@/components/StudioShell";
import { StudioProvider } from "@/context/StudioContext";

export default function HomePage() {
  return (
    <StudioProvider>
      <StudioShell />
    </StudioProvider>
  );
}
