import { useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext.jsx'
import Button from '../components/ui/Button/Button.jsx'
import styles from './NotFoundPage.module.css'

function NotFoundPage() {
    const navigate = useNavigate()
    const { user } = useAuth()

    return (
        <div className={`to-app ${styles.wrap}`}>
            <div className={styles.content}>
                <span className={styles.code}>404</span>
                <h1>Page not found</h1>
                <p>The page you're looking for doesn't exist, or it may have moved.</p>
                <Button variant="primary" onClick={() => navigate(user ? '/dashboard' : '/login/public')}>
                    {user ? '← Back to Dashboard' : '← Back to Login'}
                </Button>
            </div>
        </div>
    )
}

export default NotFoundPage