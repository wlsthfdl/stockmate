import { Navigate, Outlet } from "react-router-dom";
import { tokenStorage } from "../api/client";

// 토큰이 없으면 로그인 화면으로 보냄
export default function RequireAuth() {
  if (!tokenStorage.get()) {
    return <Navigate to="/login" replace />;
  }
  return <Outlet />;
}
