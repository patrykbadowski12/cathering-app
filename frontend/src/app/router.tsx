import { createBrowserRouter, Navigate } from 'react-router'
import { DietDetailsPage } from '@/shop/diet/DietDetailsPage'
import { HomePage } from '@/shop/HomePage'
import { NotFoundPage } from '@/shop/NotFoundPage'
import { ShopLayout } from '@/shop/ShopLayout'

export const router = createBrowserRouter([
  {
    path: '/admin',
    lazy: async () => {
      const { AdminLayout } = await import('@/admin/AdminLayout')
      return { Component: AdminLayout }
    },
    children: [
      { index: true, element: <Navigate to="diety" replace /> },
      {
        path: 'diety',
        lazy: async () => {
          const { DietsAdminPage } = await import('@/admin/diets/DietsAdminPage')
          return { Component: DietsAdminPage }
        },
      },
      {
        path: 'diety/nowa',
        lazy: async () => {
          const { NewDietPage } = await import('@/admin/diets/NewDietPage')
          return { Component: NewDietPage }
        },
      },
      {
        path: 'diety/:dietId',
        lazy: async () => {
          const { EditDietPage } = await import('@/admin/diets/EditDietPage')
          return { Component: EditDietPage }
        },
      },
      {
        path: 'jadlospis',
        lazy: async () => {
          const { MenuDietsPage } = await import('@/admin/menu/MenuDietsPage')
          return { Component: MenuDietsPage }
        },
      },
      {
        path: 'jadlospis/:dietId',
        lazy: async () => {
          const { MenuEditorPage } = await import('@/admin/menu/MenuEditorPage')
          return { Component: MenuEditorPage }
        },
      },
      { path: '*', element: <Navigate to="diety" replace /> },
    ],
  },
  {
    path: '/',
    Component: ShopLayout,
    children: [
      { index: true, Component: HomePage },
      { path: 'diety/:slug', Component: DietDetailsPage },
      { path: '*', Component: NotFoundPage },
    ],
  },
])
