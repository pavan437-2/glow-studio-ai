import {
  BrowserRouter,
  Routes,
  Route,
  Link
} from 'react-router-dom'

import HomePage from './Pages/HomePage'
import BookingPage from './Pages/BookingPage'
import ChatPage from './Pages/ChatPage'
import AdminPage from './Pages/AdminPage'

function App() {
  return (
    <BrowserRouter>

      <nav>
        <Link to="/">Glow Studio</Link>
        {' | '}
        <Link to="/book">Book</Link>
        {' | '}
        <Link to="/chat">AI Assistant</Link>
        {' | '}
        <Link to="/admin">Admin</Link>
      </nav>

      <Routes>
        <Route path="/" element={<HomePage />} />

        <Route path="/book" element={<BookingPage />} />

        <Route path="/chat" element={<ChatPage />} />

        <Route path="/admin" element={<AdminPage />} />
      </Routes>

    </BrowserRouter>
  )
}

export default App