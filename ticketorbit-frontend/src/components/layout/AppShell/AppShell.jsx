import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { useAuth } from '../../../auth/AuthContext.jsx'
import TicketOrbitLogo from '../../Logo/Logo.jsx'
import styles from './AppShell.module.css'

const COLLAPSE_KEY = 'to-sidebar-collapsed'

function AppShell({ navItems, activePath, children }) {
  const navigate = useNavigate()
  const { user, logout } = useAuth()

  const [collapsed, setCollapsed] = useState(() => {
    try {
      return localStorage.getItem(COLLAPSE_KEY) === '1'
    } catch {
      return false
    }
  })

  useEffect(() => {
    try {
      localStorage.setItem(COLLAPSE_KEY, collapsed ? '1' : '0')
    } catch {
      // ignore
    }
  }, [collapsed])

  const handleLogout = () => {
    logout()
    navigate('/login/public', { replace: true })
  }

  return (
      <div className={`to-app ${styles.shell}`}>
        <aside className={`${styles.sidebar} ${collapsed ? styles.sidebarCollapsed : ''}`}>
          <button
              type="button"
              className={styles.collapseToggle}
              onClick={() => setCollapsed((prev) => !prev)}
              aria-label={collapsed ? 'Expand sidebar' : 'Collapse sidebar'}
              title={collapsed ? 'Expand sidebar' : 'Collapse sidebar'}
          >
            <svg
                width="12"
                height="12"
                viewBox="0 0 24 24"
                fill="none"
                stroke="currentColor"
                strokeWidth="2.5"
                style={{ transform: collapsed ? 'rotate(180deg)' : 'none' }}
            >
              <polyline points="15 18 9 12 15 6" />
            </svg>
          </button>

          <div className={styles.brand}>
            <TicketOrbitLogo />
            {!collapsed && <span>TicketOrbit</span>}
          </div>

          {!collapsed && <p className={styles.navLabel}>WORKSPACE</p>}

          <nav className={styles.nav}>
            {navItems.map((item) => (
                <button
                    key={item.path}
                    type="button"
                    className={`${styles.navLink} ${activePath === item.path ? styles.navLinkActive : ''}`}
                    onClick={() => navigate(item.path)}
                    title={collapsed ? item.label : ''}
                >
                  <span className={styles.navIcon}>{item.icon}</span>
                  {!collapsed && item.label}
                </button>
            ))}
          </nav>

          <div className={styles.sidebarBottom}>
            <div className={styles.avatar} title={collapsed ? user?.name || 'Account' : ''}>
              {user?.name?.[0] || '?'}
            </div>
            {!collapsed && (
                <div className={styles.userBlock}>
                  <strong>{user?.name || 'Account'}</strong>
                  <span>{user?.role || ''}</span>
                </div>
            )}
            <button
                type="button"
                className={styles.logoutButton}
                onClick={handleLogout}
                title="Log out"
                aria-label="Log out"
            >
              <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2">
                <path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4" />
                <polyline points="16 17 21 12 16 7" />
                <line x1="21" y1="12" x2="9" y2="12" />
              </svg>
            </button>
          </div>
        </aside>

        <main className={`${styles.main} ${collapsed ? styles.mainCollapsed : ''}`}>{children}</main>
      </div>
  )
}

export default AppShell