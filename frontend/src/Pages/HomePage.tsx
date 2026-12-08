import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import api from '../services/api'

export default function HomePage() {

  const [backendStatus, setBackendStatus] =
    useState('Checking backend...')

  useEffect(() => {

    api.get('/health')
      .then((response) => {
        setBackendStatus(response.data.message)
      })
      .catch(() => {
        setBackendStatus('Backend connection failed')
      })

  }, [])

  return (
    <div>

      <h1>Welcome to Glow Studio</h1>

      <p>AI-powered salon booking assistant</p>

      <p>Server status: {backendStatus}</p>

      <Link to="/book">Book Appointment</Link>

      <br />

      <Link to="/chat">Chat with AI Assistant</Link>

      <br />

      <Link to="/admin">Admin Dashboard</Link>

    </div>
  )
}