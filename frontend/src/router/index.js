import { createRouter, createWebHashHistory } from 'vue-router';
import HomeView from '../views/HomeView.vue';
import CategoryView from '../views/CategoryView.vue';
import CartView from '../views/CartView.vue';
import ProfileView from '../views/ProfileView.vue';
import ProductDetailView from '../views/ProductDetailView.vue';
import CheckoutView from '../views/CheckoutView.vue';
import OrdersView from '../views/OrdersView.vue';
import OrderDetailView from '../views/OrderDetailView.vue';
import LoginView from '../views/LoginView.vue';
import AccountView from '../views/AccountView.vue';
import CouponsView from '../views/CouponsView.vue';
import FavoritesView from '../views/FavoritesView.vue';
import MyReviewsView from '../views/MyReviewsView.vue';
import AddressesView from '../views/AddressesView.vue';
import AdminView from '../views/AdminView.vue';

export default createRouter({
  history: createWebHashHistory(),
  routes: [
    { path: '/', name: 'home', component: HomeView },
    { path: '/category', name: 'category', component: CategoryView },
    { path: '/cart', name: 'cart', component: CartView },
    { path: '/profile', name: 'profile', component: ProfileView },
    { path: '/product/:id', name: 'product', component: ProductDetailView },
    { path: '/checkout', name: 'checkout', component: CheckoutView },
    { path: '/orders', name: 'orders', component: OrdersView },
    { path: '/orders/:orderNo', name: 'order-detail', component: OrderDetailView },
    { path: '/login', name: 'login', component: LoginView },
    { path: '/account', name: 'account', component: AccountView },
    { path: '/coupons', name: 'coupons', component: CouponsView },
    { path: '/favorites', name: 'favorites', component: FavoritesView },
    { path: '/reviews', name: 'reviews', component: MyReviewsView },
    { path: '/addresses', name: 'addresses', component: AddressesView },
    { path: '/admin', name: 'admin', component: AdminView }
  ]
});
