import { createBrowserRouter } from "react-router-dom";
import LoginPage from "../common/pages/LoginPage";
import ReservationPage from "../reservation/pages/ReservationPage";
import PhotographerBoothPage from "../reservation/pages/PhotographerBoothPage";
import PhotographerReservationsPage from "../reservation/pages/PhotographerReservationsPage";
import CommunityPage from "../community/pages/CommunityPage";
import CheckSessionRoute from "../common/components/CheckSessionRoute";
import MainLayout from "../common/layouts/MainLayout";
import MyPage from "../community/pages/MyPage";
import AdminEventPage from "../admin/pages/AdminEventPage";

const router = createBrowserRouter([
    {
        path: "/login",
        element: <LoginPage />,
    },
    {
        element: <MainLayout />,
        children: [
            // 메인 화면 -> 커뮤니티
            {
                path: "/",
                element: <CommunityPage />,
            },
            {
                path: "/community",
                element: <CommunityPage />,
            },
            // 세션 필요 화면
            {
                element: <CheckSessionRoute />,
                children: [
                    {
                        path: "/mypage",
                        element: <MyPage />,
                    },
                    {
                        path: "/reservation",
                        element: <ReservationPage />,
                    },
                    {
                        path: "/photographer/booths",
                        element: <PhotographerBoothPage />,
                    },
                    {
                        path: "/photographer/reservations",
                        element: <PhotographerReservationsPage />,
                    },
                    {
                        path: "/admin",
                        element: <AdminEventPage />,
                    }
                ],
            },
        ],
    },
]);

export default router;
