import React, { createContext, useContext, useEffect, useState } from 'react'
import { createRoot } from 'react-dom/client'
import { BrowserRouter, Link, NavLink, Navigate, Route, Routes, useNavigate, useParams } from 'react-router-dom'
import axios from 'axios'
import { Activity, ArrowRight, Building2, CalendarDays, LayoutDashboard, Menu, Moon, Stethoscope, Sun, UserRound, Users } from 'lucide-react'
import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import './styles.css'

const api = axios.create({ baseURL: import.meta.env.VITE_API_URL || 'http://localhost:8080/api' })
const Auth = createContext(null)
const statuses = ['PENDING', 'CONFIRMED', 'COMPLETED', 'CANCELLED', 'REJECTED']
const errorText = error => error.response?.data?.message || (error.response?.status === 403 ? 'Access denied.' : error.message)
const displayStatus = value => value.charAt(0) + value.slice(1).toLowerCase()
const timeLabel = value => new Date(value + 'Z').toLocaleString([], { dateStyle: 'medium', timeStyle: 'short' })

function useData(path) {
  const [result, setResult] = useState({ data: null, error: '' })
  const [version, setVersion] = useState(0)
  useEffect(() => {
    if (!path) return
    const controller = new AbortController()
    setResult({ data: null, error: '' })
    api.get(path, { signal: controller.signal }).then(({ data }) => setResult({ data, error: '' })).catch(error => {
      if (!axios.isCancel(error)) setResult({ data: null, error: errorText(error) })
    })
    return () => controller.abort()
  }, [path, version])
  return { ...result, refresh: () => setVersion(value => value + 1) }
}

function Load({ result, children }) {
  if (result.error) return <p role="alert" className="error">{result.error}</p>
  if (!result.data) return <div className="skeleton" role="status" aria-label="Loading" />
  return children(result.data)
}

function useAction() {
  const { notify } = useContext(Auth)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const run = async (action, message, after) => {
    setBusy(true)
    setError('')
    try {
      const response = await action()
      if (message) notify(message)
      after?.(response.data)
    } catch (failure) {
      setError(errorText(failure))
    } finally {
      setBusy(false)
    }
  }
  return { busy, error, run }
}

function Brand() { return <Link className="brand" to="/"><span><Activity size={23} /></span>CareConnect</Link> }

function Landing() {
  const { session } = useContext(Auth)
  return <div className="landing"><header><Brand /><Link to={session ? '/dashboard' : '/login'}>Sign in</Link></header>
    <section className="hero"><div><h1>Hospital appointments, made simpler.</h1>
      <p>Find a doctor, choose an available time, and manage your appointments in one place.</p>
      <Link className="button" to={session ? '/dashboard' : '/register'}>{session ? 'Open dashboard' : 'Create patient account'} <ArrowRight size={19} /></Link>
    </div><div className="hero-visual"><CalendarDays size={104} /><Stethoscope size={55} /></div></section>
    <footer>CareConnect scheduling demo. Use fictional information.</footer></div>
}

function AuthForm({ register = false }) {
  const { session, setSession } = useContext(Auth)
  const action = useAction()
  const navigate = useNavigate()
  if (session) return <Navigate to="/dashboard" replace />
  function submit(event) {
    event.preventDefault()
    const input = Object.fromEntries(new FormData(event.currentTarget))
    action.run(() => api.post(register ? '/auth/register' : '/auth/login', input), '', data => {
      setSession(data)
      navigate('/dashboard')
    })
  }
  return <div className="auth-page"><Brand /><form className="panel auth-form" onSubmit={submit}>
    <h1>{register ? 'Create patient account' : 'Sign in'}</h1>
    {register && <label>Name<input name="name" required maxLength={255} autoComplete="name" /></label>}
    <label>Email<input type="email" name="email" required maxLength={254} autoComplete="email" /></label>
    <label>Password<input type="password" name="password" required minLength={register ? 8 : undefined} maxLength={72} autoComplete={register ? 'new-password' : 'current-password'} /></label>
    {action.error && <p role="alert" className="error">{action.error}</p>}
    <button disabled={action.busy}>{register ? 'Register' : 'Sign in'}</button>
    <Link to={register ? '/login' : '/register'}>{register ? 'Already registered? Sign in' : 'Create a patient account'}</Link>
  </form></div>
}

function Shell() {
  const { session, setSession } = useContext(Auth)
  const [collapsed, setCollapsed] = useState(false)
  const [dark, setDark] = useState(() => localStorage.getItem('careconnect-theme') === 'dark')
  useEffect(() => {
    document.documentElement.dataset.theme = dark ? 'dark' : 'light'
    localStorage.setItem('careconnect-theme', dark ? 'dark' : 'light')
  }, [dark])
  if (!session) return <Navigate to="/login" replace />
  const { profile } = session
  const nav = [
    ['/dashboard', 'Dashboard', LayoutDashboard], ['/doctors', 'Doctors', Stethoscope],
    ['/appointments', 'Appointments', CalendarDays],
    ...(profile.role === 'ADMIN' ? [['/patients', 'Patients', Users], ['/departments', 'Departments', Building2]] : []),
    ...(profile.role === 'DOCTOR' ? [['/availability', 'Availability', CalendarDays]] : []),
    ['/profile', 'Profile', UserRound]
  ]
  const allow = (role, element) => profile.role === role ? element : <Notice title="Access denied" />
  return <div className={collapsed ? 'workspace collapsed' : 'workspace'}>
    <aside><Brand /><nav>{nav.map(([path, label, Icon]) => <NavLink key={path} to={path}><Icon size={19} />{label}</NavLink>)}</nav></aside>
    <div className="workspace-body"><header className="toolbar">
      <button className="icon" aria-label="Toggle navigation" aria-expanded={!collapsed} onClick={() => setCollapsed(!collapsed)}><Menu size={21} /></button>
      <div className="toolbar-user"><span>{profile.name} · {displayStatus(profile.role)}</span>
        <button className="icon" aria-label={dark ? 'Light theme' : 'Dark theme'} onClick={() => setDark(!dark)}>{dark ? <Sun size={20} /> : <Moon size={20} />}</button>
        <button className="secondary" onClick={() => setSession(null)}>Sign out</button></div>
    </header><main><Routes>
      <Route path="/dashboard" element={<Dashboard />} /><Route path="/doctors" element={<Doctors />} />
      <Route path="/book/:doctorId" element={allow('PATIENT', <Booking />)} />
      <Route path="/reschedule/:appointmentId" element={allow('PATIENT', <Booking />)} />
      <Route path="/appointments" element={<Appointments />} />
      <Route path="/patients" element={allow('ADMIN', <Manage key="patients" kind="patients" />)} />
      <Route path="/departments" element={allow('ADMIN', <Manage key="departments" kind="departments" />)} />
      <Route path="/availability" element={allow('DOCTOR', <Availability />)} />
      <Route path="/profile" element={<Profile />} /><Route path="*" element={<Notice title="Page not found" />} />
    </Routes></main></div></div>
}

function Notice({ title }) { return <section className="panel"><h1>{title}</h1><Link to="/dashboard">Back to dashboard</Link></section> }

function Dashboard() {
  const { session } = useContext(Auth)
  const result = useData('/dashboard/' + session.profile.role.toLowerCase())
  return <><h1>Dashboard</h1><Load result={result}>{data => <>
    <div className="cards">{['appointments', 'doctors', 'patients'].filter(key => key in data).map(key =>
      <article className="panel stat" key={key}><span>{displayStatus(key)}</span><strong>{data[key]}</strong></article>)}</div>
    <section className="panel chart"><h2>Appointments by status</h2>
      <ResponsiveContainer width="100%" height={270}><BarChart data={Object.entries(data.statuses).map(([key, count]) => ({ status: displayStatus(key), count }))}>
        <CartesianGrid vertical={false} strokeDasharray="4 4" /><XAxis dataKey="status" tick={{ fontSize: 12 }} /><YAxis allowDecimals={false} /><Tooltip /><Bar name="Appointments" dataKey="count" fill="#0d9488" radius={[5, 5, 0, 0]} />
      </BarChart></ResponsiveContainer>
    </section></>}</Load></>
}

function Pager({ data, page, setPage }) {
  if (data.totalPages < 2) return null
  return <div className="pager"><button className="secondary" disabled={data.first} onClick={() => setPage(page - 1)}>Previous</button>
    <span>Page {page + 1} of {data.totalPages}</span><button className="secondary" disabled={data.last} onClick={() => setPage(page + 1)}>Next</button></div>
}

function Doctors() {
  const { session } = useContext(Auth)
  const admin = session.profile.role === 'ADMIN' && !session.profile.demoReadOnly
  const [search, setSearch] = useState('')
  const [department, setDepartment] = useState('')
  const [page, setPage] = useState(0)
  const [edit, setEdit] = useState(null)
  const departments = useData('/departments')
  const params = new URLSearchParams({ search, page, size: '9' })
  if (department) params.set('departmentId', department)
  const result = useData('/doctors?' + params)
  const action = useAction()
  function save(event) {
    event.preventDefault()
    const input = Object.fromEntries(new FormData(event.currentTarget))
    action.run(() => edit.id ? api.put('/doctors/' + edit.id, input) : api.post('/doctors', input),
      'Doctor saved.', () => { setEdit(null); result.refresh() })
  }
  return <><div className="heading"><h1>Doctors</h1>{admin && <button onClick={() => setEdit({})}>Add doctor</button>}</div>
    <div className="filters"><label>Search doctors<input type="search" value={search} onChange={event => { setSearch(event.target.value); setPage(0) }} /></label>
      <label>Department<select value={department} onChange={event => { setDepartment(event.target.value); setPage(0) }}><option value="">All departments</option>
        {departments.data?.map(item => <option key={item.id} value={item.id}>{item.name}</option>)}</select></label></div>
    {edit && <form className="panel form-grid" key={edit.id || 'new'} onSubmit={save}>
      <label>Name<input name="name" defaultValue={edit.name} required /></label>
      {!edit.id && <><label>Email<input name="email" type="email" required /></label><label>Temporary password<input name="password" type="password" minLength={8} maxLength={72} required /></label></>}
      <label>Specialization<input name="specialization" defaultValue={edit.specialization} required /></label>
      <label>Department<select name="departmentId" required defaultValue={edit.departmentId || ''}><option value="">Select department</option>
        {departments.data?.map(item => <option key={item.id} value={item.id}>{item.name}</option>)}</select></label>
      <div className="actions"><button disabled={action.busy}>Save doctor</button><button type="button" className="secondary" onClick={() => setEdit(null)}>Close</button></div>
    </form>}
    {action.error && <p role="alert" className="error">{action.error}</p>}
    <Load result={result}>{data => <>{!data.content.length && <p className="panel">No matching doctors.</p>}
      <div className="cards">{data.content.map(item => <article className="panel doctor-card" key={item.id}>
        <span className="avatar"><Stethoscope size={24} /></span><h2>{item.name}</h2><p>{item.specialization} · {item.department}</p>
        {!item.active && <p>Inactive</p>}
        {session.profile.role === 'PATIENT' && <Link className="button" to={'/book/' + item.id}>View available times</Link>}
        {admin && <div className="actions"><button className="secondary" onClick={() => setEdit(item)}>Edit</button>
          {item.active && <button className="secondary" disabled={action.busy} onClick={() => {
            if (window.confirm('Deactivate this doctor?')) action.run(() => api.delete('/doctors/' + item.id), 'Doctor deactivated.', result.refresh)
          }}>Deactivate</button>}</div>}
      </article>)}</div><Pager data={data} page={page} setPage={setPage} /></>}</Load>
  </>
}

function Booking() {
  const { doctorId, appointmentId } = useParams()
  const [selectedDoctor, setDoctor] = useState('')
  const [slotId, setSlot] = useState('')
  const doctor = useData(doctorId ? '/doctors/' + doctorId : null)
  const doctors = useData(appointmentId ? '/doctors?size=100' : null)
  const target = doctorId || selectedDoctor
  const slots = useData(target ? '/doctors/' + target + '/availability' : null)
  const action = useAction()
  const navigate = useNavigate()
  return <><h1>{appointmentId ? 'Reschedule appointment' : 'Book appointment'}</h1>
    <form className="panel form-grid" onSubmit={event => {
      event.preventDefault()
      if (!slotId || !window.confirm('Confirm this appointment time?')) return
      const input = { slotId: Number(slotId) }
      action.run(() => appointmentId ? api.put('/appointments/' + appointmentId + '/reschedule', input) : api.post('/appointments', input),
        appointmentId ? 'Appointment rescheduled.' : 'Appointment requested.', () => navigate('/appointments'))
    }}>
      {doctorId ? <Load result={doctor}>{item => <h2>{item.name}</h2>}</Load> : <Load result={doctors}>{data =>
        <label>Doctor<select value={selectedDoctor} onChange={event => { setDoctor(event.target.value); setSlot('') }} required>
          <option value="">Select a doctor</option>{data.content.map(item => <option key={item.id} value={item.id}>{item.name}</option>)}
        </select></label>}</Load>}
      {target && <Load result={slots}>{data => data.length ? <label>Available date and time<select value={slotId} required onChange={event => setSlot(event.target.value)}>
        <option value="">Select a time</option>{data.map(slot => <option key={slot.id} value={slot.id}>{timeLabel(slot.startsAt)}</option>)}
      </select></label> : <p>No available times.</p>}</Load>}
      {action.error && <p className="error" role="alert">{action.error}</p>}
      <button disabled={!slotId || action.busy}>{appointmentId ? 'Save new time' : 'Request appointment'}</button>
    </form></>
}

function Appointments() {
  const { session } = useContext(Auth)
  const role = session.profile.role
  const [page, setPage] = useState(0)
  const [filters, setFilters] = useState({})
  const params = new URLSearchParams({ page, size: '10' })
  Object.entries(filters).forEach(([key, value]) => { if (value) params.set(key, value) })
  const result = useData('/appointments?' + params)
  const doctors = useData(role === 'ADMIN' ? '/doctors?size=100' : null)
  const departments = useData(role === 'ADMIN' ? '/departments' : null)
  const action = useAction()
  const filter = name => event => { setFilters({ ...filters, [name]: event.target.value }); setPage(0) }
  const change = (item, next) => {
    if (!window.confirm(displayStatus(next) + ' this appointment?')) return
    action.run(() => next === 'CANCELLED' ? api.patch('/appointments/' + item.id + '/cancel') :
      api.patch('/appointments/' + item.id + '/status', { status: next }), 'Appointment updated.', result.refresh)
  }
  return <><h1>Appointments</h1><div className="filters">
    <label>Date (UTC)<input type="date" onChange={filter('date')} /></label>
    <label>Status<select onChange={filter('status')}><option value="">All statuses</option>{statuses.map(value => <option key={value} value={value}>{displayStatus(value)}</option>)}</select></label>
    {role === 'ADMIN' && <><label>Doctor<select onChange={filter('doctorId')}><option value="">All doctors</option>{doctors.data?.content.map(item => <option key={item.id} value={item.id}>{item.name}</option>)}</select></label>
      <label>Department<select onChange={filter('departmentId')}><option value="">All departments</option>{departments.data?.map(item => <option key={item.id} value={item.id}>{item.name}</option>)}</select></label></>}
  </div>{action.error && <p className="error" role="alert">{action.error}</p>}
    <Load result={result}>{data => <><div className="panel table-wrap"><table><thead><tr><th>Doctor</th><th>Patient</th><th>Date and time</th><th>Status</th><th>Actions</th></tr></thead>
      <tbody>{data.content.map(item => {
        const future = new Date(item.startsAt + 'Z').getTime() > Date.now()
        return <tr key={item.id}><td>{item.doctor}<small>{item.department}</small></td><td>{item.patient}</td><td>{timeLabel(item.startsAt)}</td><td><span className="status">{displayStatus(item.status)}</span></td>
          <td><div className="actions">
            {role === 'PATIENT' && future && ['PENDING', 'CONFIRMED'].includes(item.status) && <><Link to={'/reschedule/' + item.id}>Reschedule</Link><button className="secondary" disabled={action.busy} onClick={() => change(item, 'CANCELLED')}>Cancel</button></>}
            {role === 'DOCTOR' && item.status === 'PENDING' && <>{future && <button disabled={action.busy} onClick={() => change(item, 'CONFIRMED')}>Accept</button>}<button className="secondary" disabled={action.busy} onClick={() => change(item, 'REJECTED')}>Reject</button></>}
            {role === 'DOCTOR' && !future && item.status === 'CONFIRMED' && <button disabled={action.busy} onClick={() => change(item, 'COMPLETED')}>Complete</button>}
          </div></td></tr>
      })}</tbody></table>{!data.content.length && <p>No appointments match these filters.</p>}</div>
    <Pager data={data} page={page} setPage={setPage} /></>}</Load></>
}

function Manage({ kind }) {
  const { session } = useContext(Auth)
  const canEdit = !session.profile.demoReadOnly
  const [edit, setEdit] = useState(null)
  const [page, setPage] = useState(0)
  const isPatient = kind === 'patients'
  const result = useData('/' + kind + (isPatient ? '?size=10&page=' + page : ''))
  const action = useAction()
  return <><div className="heading"><h1>{displayStatus(kind)}</h1>{!isPatient && canEdit && <button onClick={() => setEdit({})}>Add department</button>}</div>
    {edit && <form className="panel form-grid" key={edit.id || 'new'} onSubmit={event => {
      event.preventDefault()
      const input = Object.fromEntries(new FormData(event.currentTarget))
      action.run(() => edit.id ? api.put('/' + kind + '/' + edit.id, input) : api.post('/' + kind, input),
        'Changes saved.', () => { setEdit(null); result.refresh() })
    }}><label>Name<input name="name" defaultValue={edit.name || ''} required maxLength={255} /></label>
      <div className="actions"><button disabled={action.busy}>Save</button><button type="button" className="secondary" onClick={() => setEdit(null)}>Close</button></div></form>}
    {action.error && <p role="alert" className="error">{action.error}</p>}
    <Load result={result}>{data => {
      const items = isPatient ? data.content : data
      return <><div className="panel table-wrap"><table><thead><tr><th>Name</th>{isPatient && <th>Email</th>}{canEdit && <th>Actions</th>}</tr></thead>
        <tbody>{items.map(item => <tr key={item.id}><td>{item.name}</td>{isPatient && <td>{item.email}</td>}{canEdit && <td><button className="secondary" onClick={() => setEdit(item)}>Edit</button></td>}</tr>)}</tbody></table>
        {!items.length && <p>No records yet.</p>}</div>{isPatient && <Pager data={data} page={page} setPage={setPage} />}</>
    }}</Load></>
}

function Availability() {
  const dashboard = useData('/dashboard/doctor')
  const doctorId = dashboard.data?.doctorId
  const availability = useData(doctorId ? '/doctors/' + doctorId + '/availability' : null)
  const action = useAction()
  return <><h1>Availability</h1><Load result={dashboard}>{() => <form className="panel form-grid" onSubmit={event => {
    event.preventDefault()
    const form = event.currentTarget
    const startsAt = new Date(new FormData(form).get('time')).toISOString().slice(0, 19)
    action.run(() => api.post('/doctors/' + doctorId + '/availability', { startsAt }), 'Time slot added.', () => {
      form.reset()
      availability.refresh()
    })
  }}><label>New time slot (local time)<input name="time" type="datetime-local" required /></label>
    <button disabled={action.busy}>Add slot</button>
    {action.error && <p role="alert" className="error">{action.error}</p>}</form>}</Load>
    {doctorId && <Load result={availability}>{data => <section className="panel"><h2>Available slots</h2>
      {data.length ? <ul>{data.map(slot => <li className="actions" key={slot.id}>{timeLabel(slot.startsAt)}
        <button className="secondary" disabled={action.busy} onClick={() => {
          if (window.confirm('Withdraw this time slot?')) {
            action.run(() => api.delete('/doctors/' + doctorId + '/availability/' + slot.id), 'Time slot withdrawn.', availability.refresh)
          }
        }}>Withdraw</button></li>)}</ul> : <p>No open time slots.</p>}</section>}</Load>}</>
}

function Profile() {
  const { session, setSession } = useContext(Auth)
  const action = useAction()
  return <><h1>Profile</h1><form className="panel form-grid" onSubmit={event => {
    event.preventDefault()
    const input = Object.fromEntries(new FormData(event.currentTarget))
    action.run(() => api.put('/profile', input), 'Profile updated.', profile => setSession({ ...session, profile }))
  }}><label>Name<input name="name" defaultValue={session.profile.name} required maxLength={255} readOnly={session.profile.demoReadOnly} /></label>
    <label>Email<input readOnly value={session.profile.email} /></label>
    {!session.profile.demoReadOnly && <button disabled={action.busy}>Save profile</button>}{action.error && <p role="alert" className="error">{action.error}</p>}
  </form></>
}

function App() {
  const [session, updateSession] = useState(null)
  const [toast, setToast] = useState('')
  function setSession(value) {
    if (value) api.defaults.headers.common.Authorization = 'Bearer ' + value.token
    else delete api.defaults.headers.common.Authorization
    updateSession(value)
  }
  useEffect(() => {
    const id = api.interceptors.response.use(response => response, error => {
      if (error.response?.status === 401 && !error.config?.url?.startsWith('/auth/')) setSession(null)
      return Promise.reject(error)
    })
    return () => api.interceptors.response.eject(id)
  }, [])
  useEffect(() => {
    if (!toast) return
    const timer = setTimeout(() => setToast(''), 3500)
    return () => clearTimeout(timer)
  }, [toast])
  return <Auth.Provider value={{ session, setSession, notify: setToast }}>
    <Routes><Route path="/" element={<Landing />} /><Route path="/login" element={<AuthForm />} />
      <Route path="/register" element={<AuthForm register />} /><Route path="/*" element={<Shell />} /></Routes>
    {toast && <div className="toast" role="status">{toast}</div>}
  </Auth.Provider>
}

createRoot(document.getElementById('root')).render(<BrowserRouter><App /></BrowserRouter>)

