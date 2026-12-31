const TOKEN_KEY = "stockmate.accessToken";

// 토큰 보관 (MVP: localStorage)
export const tokenStorage = {
  get: () => localStorage.getItem(TOKEN_KEY),
  set: (token: string) => localStorage.setItem(TOKEN_KEY, token),
  clear: () => localStorage.removeItem(TOKEN_KEY),
};

// 백엔드 ErrorResponse({"message": "..."})를 담는 에러
export class ApiError extends Error {
  readonly status: number;

  constructor(status: number, message: string) {
    super(message);
    this.status = status;
  }
}

// 모든 API 호출의 공통 입구: /api 접두사, JSON, 토큰, 에러 변환
export async function apiFetch<T>(
  path: string,
  init: RequestInit = {},
): Promise<T> {
  const headers = new Headers(init.headers);
  if (init.body !== undefined) {
    headers.set("Content-Type", "application/json");
  }
  const token = tokenStorage.get();
  if (token) {
    headers.set("Authorization", `Bearer ${token}`);
  }

  const response = await fetch(`/api${path}`, { ...init, headers });

  if (!response.ok) {
    const message = await readErrorMessage(response);
    if (response.status === 401) {
      tokenStorage.clear(); // 만료·위조 토큰이면 버림 → 화면에서 로그인으로 보냄
    }
    throw new ApiError(response.status, message);
  }

  if (response.status === 204) {
    return undefined as T; // 삭제처럼 본문 없는 응답
  }
  return (await response.json()) as T;
}

async function readErrorMessage(response: Response): Promise<string> {
  try {
    const body = await response.json();
    return typeof body?.message === "string"
      ? body.message
      : `요청 실패 (${response.status})`;
  } catch {
    return `요청 실패 (${response.status})`;
  }
}
