import { createRootRoute, createRoute, Outlet } from '@tanstack/react-router'
import { OrderPage } from '../pages/order-page'

const rootRoute = createRootRoute({ component: Outlet })
const orderRoute = createRoute({ getParentRoute: () => rootRoute, path: '/', component: OrderPage })

export const routeTree = rootRoute.addChildren([orderRoute])
