import { Route, Routes } from 'react-router-dom'
import './App.css'
import { Header } from './components/Header'
import { AdminOrderDetailPage } from './pages/admin/AdminOrderDetailPage'
import { AdminOrderListPage } from './pages/admin/AdminOrderListPage'
import { CartPage } from './pages/cart/CartPage'
import { NotFound } from './pages/error/NotFound'
import { Home } from './pages/Home'
import { Join } from './pages/member/Join'
import { Login } from './pages/member/Login'
import { OrderDetailPage } from './pages/order/OrderDetailPage'
import { OrderFormPage } from './pages/order/OrderFormPage'
import { OrderListPage } from './pages/order/OrderListPage'
import { ProductDetail } from './pages/product/ProductDetail'
import { ProductList } from './pages/product/ProductList'

// 주소별로 보여 줄 화면을 연결합니다.
function App() {
  return (
    <>
      <Header />
      <Routes>
        <Route path="/" element={<Home />} />
        <Route path="/members/join" element={<Join />} />
        <Route path="/members/login" element={<Login />} />
        <Route path="/products" element={<ProductList />} />
        <Route path="/products/:productId" element={<ProductDetail />} />
        <Route path="/cart" element={<CartPage />} />
        <Route path="/orders/new" element={<OrderFormPage />} />
        <Route path="/orders" element={<OrderListPage />} />
        <Route path="/orders/:orderId" element={<OrderDetailPage />} />
        <Route path="/admin/orders" element={<AdminOrderListPage />} />
        <Route path="/admin/orders/:orderId" element={<AdminOrderDetailPage />} />
        <Route path="*" element={<NotFound />} />
      </Routes>
    </>
  )
}

export default App
