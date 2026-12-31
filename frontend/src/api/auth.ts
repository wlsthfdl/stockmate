import { apiFetch, tokenStorage } from "./client";
import type { LoginResponse } from "./types";

export async function login(email: string, password: string): Promise<void> {
  const { token } = await apiFetch<LoginResponse>("/users/login", {
    method: "POST",
    body: JSON.stringify({ email, password }),
  });
  tokenStorage.set(token);
}

export function logout(): void {
  tokenStorage.clear();
}
