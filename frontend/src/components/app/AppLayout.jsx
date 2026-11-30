import { useCallback, useEffect, useRef, useState } from 'react'
import { Outlet, useLocation } from 'react-router-dom'
import Sidebar from './Sidebar'
import Topbar from './Topbar'

export default function AppLayout() {
  const [sidebarOpen, setSidebarOpen] = useState(false)
  const [notificationsOpen, setNotificationsOpen] = useState(false)
  const location = useLocation()
  const sidebarRef = useRef(null)
  const frameRef = useRef(null)
  const skipLinkRef = useRef(null)
  const previousFocusRef = useRef(null)
  const restoreSidebarFocusRef = useRef(false)
  const isFirstRouteRef = useRef(true)

  const closeSidebar = useCallback((options = {}) => {
    restoreSidebarFocusRef.current = Boolean(options.restoreFocus)
    setSidebarOpen(false)
  }, [])

  const openSidebar = useCallback(() => {
    restoreSidebarFocusRef.current = false
    setSidebarOpen(true)
  }, [])

  useEffect(() => {
    setSidebarOpen(false)
    setNotificationsOpen(false)
    if (isFirstRouteRef.current) {
      isFirstRouteRef.current = false
      return
    }
    const content = document.getElementById('app-content')
    window.requestAnimationFrame(() => content?.focus())
  }, [location.pathname])

  useEffect(() => {
    if (!sidebarOpen) return undefined
    previousFocusRef.current = document.activeElement
    const sidebar = sidebarRef.current
    const getFocusables = () =>
      Array.from(
        sidebar?.querySelectorAll(
          'a[href], button:not([disabled]), input:not([disabled]), [tabindex]:not([tabindex="-1"])',
        ) ?? [],
      ).filter((element) => element.offsetParent !== null)

    const closeButton = sidebar?.querySelector('.app-sidebar__close')
    const initialTarget =
      closeButton && closeButton.offsetParent !== null ? closeButton : getFocusables()[0]
    initialTarget?.focus()

    const onKeyDown = (event) => {
      if (event.key !== 'Tab') return
      const focusables = getFocusables()
      if (!focusables.length) return
      const first = focusables[0]
      const last = focusables[focusables.length - 1]
      if (event.shiftKey && document.activeElement === first) {
        event.preventDefault()
        last.focus()
      } else if (!event.shiftKey && document.activeElement === last) {
        event.preventDefault()
        first.focus()
      }
    }

    document.addEventListener('keydown', onKeyDown)
    return () => {
      document.removeEventListener('keydown', onKeyDown)
    }
  }, [sidebarOpen])

  useEffect(() => {
    if (frameRef.current) frameRef.current.inert = sidebarOpen
    if (skipLinkRef.current) skipLinkRef.current.inert = sidebarOpen
    if (sidebarOpen) return
    const previous = previousFocusRef.current
    previousFocusRef.current = null
    if (restoreSidebarFocusRef.current && previous instanceof HTMLElement) previous.focus()
    restoreSidebarFocusRef.current = false
  }, [sidebarOpen])

  useEffect(() => {
    if (!sidebarOpen) return undefined
    const previous = document.body.style.overflow
    document.body.style.overflow = 'hidden'
    return () => {
      document.body.style.overflow = previous
    }
  }, [sidebarOpen])

  useEffect(() => {
    const onKeyDown = (event) => {
      if (event.key !== 'Escape') return
      closeSidebar({ restoreFocus: true })
      setNotificationsOpen(false)
    }
    window.addEventListener('keydown', onKeyDown)
    return () => window.removeEventListener('keydown', onKeyDown)
  }, [closeSidebar])

  return (
    <div className="app-shell">
      <a className="skip-link" href="#app-content" ref={skipLinkRef}>
        Pular para o conteúdo
      </a>

      <Sidebar open={sidebarOpen} onClose={closeSidebar} sidebarRef={sidebarRef} />

      {sidebarOpen && (
        <button
          className="app-drawer-scrim"
          type="button"
          aria-label="Fechar menu"
          aria-hidden="true"
          tabIndex={-1}
          onClick={() => closeSidebar({ restoreFocus: true })}
        />
      )}

      <div className="app-frame" ref={frameRef}>
        <Topbar
          sidebarOpen={sidebarOpen}
          onOpenMenu={openSidebar}
          notificationsOpen={notificationsOpen}
          setNotificationsOpen={setNotificationsOpen}
        />
        <main className="app-content" id="app-content" tabIndex="-1">
          <Outlet />
        </main>
      </div>
    </div>
  )
}
