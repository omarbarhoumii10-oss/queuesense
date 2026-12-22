import { BrowserRouter, Route, Routes } from 'react-router-dom';
import NavBar from './components/NavBar.jsx';
import ExplorePage from './pages/ExplorePage.jsx';
import HomePage from './pages/HomePage.jsx';
import BusinessDashboardPage from './pages/BusinessDashboardPage.jsx';
import ComingSoonPage from './pages/ComingSoonPage.jsx';

export default function App() {
  return (
    <BrowserRouter>
      <NavBar />
      <Routes>
        <Route path="/" element={<HomePage />} />
        <Route path="/map" element={<ExplorePage />} />
        <Route path="/business" element={<BusinessDashboardPage />} />
        <Route path="/about" element={<ComingSoonPage title="About" />} />
        <Route path="/pricing" element={<ComingSoonPage title="Pricing" />} />
        <Route path="*" element={<ComingSoonPage title="Page not found" />} />
      </Routes>
    </BrowserRouter>
  );
}
