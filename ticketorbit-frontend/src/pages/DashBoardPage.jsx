import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext'
import api from '../api/axios.js'
import AppShell from '../components/layout/AppShell/AppShell.jsx'
import { getNavItems } from '../components/layout/AppShell/navItems.js'
import Button from '../components/ui/Button/Button.jsx'
import StatCard from '../components/ui/StatCard/StatCard.jsx'
import Badge from '../components/ui/Badge/Badge.jsx'
import Spinner from '../components/ui/Spinner/Spinner.jsx'
import Alert from '../components/ui/Alert/Alert.jsx'
import styles from './DashBoardPage.module.css'

const ROLE_COPY = {
  CUSTOMER: {
    heading: 'Track your support tickets',
    body: 'See the status of everything you have raised, or open a new ticket if something is still broken.',
    ctaLabel: 'Go to My Tickets',
    ctaPath: '/tickets',
  },
  AGENT: {
    heading: 'Your assigned queue',
    body: 'Jump into the tickets routed to you and keep the conversation moving.',
    ctaLabel: 'Go to Assigned Tickets',
    ctaPath: '/tickets/assigned',
  },
  ADMIN: {
    heading: 'Keep the queue balanced',
    body: 'Assign incoming tickets to agents and rebalance workload as it comes in.',
    ctaLabel: 'Go to Ticket Assignment',
    ctaPath: '/tickets/admin',
  },
}

function DashboardPage() {
  const { user } = useAuth()
  const navigate = useNavigate()
  const copy = ROLE_COPY[user?.role] || ROLE_COPY.CUSTOMER

  const [summary, setSummary] = useState(null)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')

  useEffect(() => {
    if (user?.role !== 'ADMIN') return

    const fetchSummary = async () => {
      setLoading(true)
      setError('')
      try {
        const response = await api.get('/api/v1/admin/dashboard/summary')
        setSummary(response.data)
      } catch (err) {
        setError(
            err.response?.data?.message ||
            'Dashboard summary could not be loaded.'
        )
      } finally {
        setLoading(false)
      }
    }

    fetchSummary()
  }, [user?.role])

  return (
      <AppShell navItems={getNavItems(user?.role)} activePath="/dashboard">
        <header className={styles.header}>
          <p className={styles.breadcrumb}>Workspace / Dashboard</p>
          <h1>Welcome, {user?.name}</h1>
          <p className={styles.subtitle}>{copy.heading}</p>
        </header>

        {user?.role === 'ADMIN' && (
            <section className={styles.summarySection}>
              {loading ? (
                  <Spinner label="Loading summary..." />
              ) : error ? (
                  <Alert variant="error">{error}</Alert>
              ) : summary ? (
                  <>
                    <div className={styles.stats}>
                      <StatCard label="Total Active" value={summary.totalActive} />
                      <StatCard
                          label="Unassigned"
                          value={summary.unassignedCount}
                          tone={summary.unassignedCount > 0 ? 'warn' : undefined}
                          description="Needs an agent"
                      />
                    </div>

                    <div className={styles.breakdownGrid}>
                      <div className={styles.breakdownCard}>
                        <h3>By status</h3>
                        <ul className={styles.breakdownList}>
                          {Object.entries(summary.countsByStatus).map(([status, count]) => (
                              <li key={status}>
                                <Badge kind="status" value={status} />
                                <span className={styles.count}>{count}</span>
                              </li>
                          ))}
                        </ul>
                      </div>

                      <div className={styles.breakdownCard}>
                        <h3>By priority</h3>
                        <ul className={styles.breakdownList}>
                          {Object.entries(summary.countsByPriority).map(([priority, count]) => (
                              <li key={priority}>
                                <Badge kind="priority" value={priority} />
                                <span className={styles.count}>{count}</span>
                              </li>
                          ))}
                        </ul>
                      </div>
                    </div>
                  </>
              ) : null}
            </section>
        )}

        <section className={styles.card}>
          <p>{copy.body}</p>
          <Button variant="primary" onClick={() => navigate(copy.ctaPath)}>
            {copy.ctaLabel} →
          </Button>
        </section>
      </AppShell>
  )
}

export default DashboardPage