import React, { useEffect, useState } from "react";
import { createRoot } from "react-dom/client";
import {
  ArrowRight, CalendarDays, Check, Clock3, Heart, MapPin,
  Menu, Search, ShieldCheck, Stethoscope, UserRound, X
} from "lucide-react";
import "./style.css";

const API = (import.meta.env.VITE_API_URL || "http://localhost:8080").replace(/\/$/, "");
const slots = ["09:00 AM", "10:30 AM", "12:00 PM", "02:00 PM", "03:30 PM", "05:00 PM"];

const photo = (image, width = 720, height = 600) => {
  if (image?.startsWith("/uploads/")) return `${API}${image}`;
  if (image?.startsWith("http://") || image?.startsWith("https://")) return image;
  return `https://images.unsplash.com/${image || "photo-1559839734-2b71ea197ec2"}?auto=format&fit=crop&w=${width}&h=${height}&q=84`;
};

function CountUp({ value }) {
  const [shown, setShown] = useState(0);

  useEffect(() => {
    if (window.matchMedia("(prefers-reduced-motion: reduce)").matches) {
      setShown(value);
      return;
    }
    let frame;
    const started = performance.now();
    const animate = now => {
      const progress = Math.min((now - started) / 700, 1);
      setShown(Math.round(value * (1 - (1 - progress) ** 3)));
      if (progress < 1) frame = requestAnimationFrame(animate);
    };
    frame = requestAnimationFrame(animate);
    return () => cancelAnimationFrame(frame);
  }, [value]);

  return <>{shown.toLocaleString()}</>;
}

function App() {
  const [page, setPage] = useState("home");
  const [query, setQuery] = useState("");
  const [specialty, setSpecialty] = useState("All specialties");
  const [doctors, setDoctors] = useState([]);
  const [directory, setDirectory] = useState({ items: [], totalElements: 0, page: 0, totalPages: 0 });
  const [directoryLoading, setDirectoryLoading] = useState(false);
  const [directoryError, setDirectoryError] = useState("");
  const [directoryPage, setDirectoryPage] = useState(0);
  const [city, setCity] = useState("");
  const [minFee, setMinFee] = useState("");
  const [maxFee, setMaxFee] = useState("");
  const [minExperience, setMinExperience] = useState("");
  const [maxExperience, setMaxExperience] = useState("");
  const [availableOn, setAvailableOn] = useState("");
  const [sort, setSort] = useState("name");
  const [stats, setStats] = useState(null);
  const [statsError, setStatsError] = useState(false);
  const [doctor, setDoctor] = useState(null);
  const [loadingDoctors, setLoadingDoctors] = useState(true);
  const [doctorError, setDoctorError] = useState("");
  const [mobileOpen, setMobileOpen] = useState(false);
  const [modal, setModal] = useState("");
  const [register, setRegister] = useState(false);
  const [authError, setAuthError] = useState("");
  const [toast, setToast] = useState("");
  const [date, setDate] = useState("");
  const [slot, setSlot] = useState("");
  const [rescheduleId, setRescheduleId] = useState(null);
  const [reason, setReason] = useState("");
  const [bookedSlots, setBookedSlots] = useState([]);
  const [loadingSlots, setLoadingSlots] = useState(false);
  const [slotsError, setSlotsError] = useState("");
  const [token, setToken] = useState(() => localStorage.getItem("mb-token") || "");
  const [name, setName] = useState(() => localStorage.getItem("mb-name") || "");
  const [role, setRole] = useState(() => localStorage.getItem("mb-role") || "PATIENT");
  const [appointments, setAppointments] = useState([]);
  const [appointmentsLoading, setAppointmentsLoading] = useState(false);
  const [appointmentsError, setAppointmentsError] = useState(false);
  const [appointmentsRetry, setAppointmentsRetry] = useState(0);

  const signed = Boolean(token);

  useEffect(() => {
    let active = true;
    setLoadingDoctors(true);
    fetch(`${API}/api/doctors`)
      .then(async response => {
        if (!response.ok) throw new Error("Could not load doctors");
        return response.json();
      })
      .then(rows => {
        if (!active) return;
        setDoctors(rows.map(d => ({
          id: d.id,
          name: d.name,
          specialty: d.specialty,
          experience: d.experience,
          fee: d.fee,
          location: d.location,
          image: d.image,
          about: d.about
        })));
      })
      .catch(() => {
        if (active) setDoctorError("We could not reach the care directory.");
      })
      .finally(() => active && setLoadingDoctors(false));
    return () => { active = false; };
  }, []);

  useEffect(() => {
    let active = true;
    setStatsError(false);
    fetch(`${API}/api/public/stats`)
      .then(response => {
        if (!response.ok) throw new Error("Could not load directory statistics");
        return response.json();
      })
      .then(data => active && setStats(data))
      .catch(() => active && setStatsError(true));
    return () => { active = false; };
  }, []);

  useEffect(() => {
    if (page !== "doctors") return undefined;
    let active = true;
    const controller = new AbortController();
    const timeout = window.setTimeout(() => {
      const params = new URLSearchParams({
        q: query,
        specialty: specialty === "All specialties" ? "" : specialty,
        city,
        minFee,
        maxFee,
        minExperience,
        maxExperience,
        availableOn,
        sort,
        page: String(directoryPage),
        size: "9"
      });
      setDirectoryLoading(true);
      setDirectoryError("");
      fetch(`${API}/api/doctors/search?${params}`, { signal: controller.signal })
        .then(async response => {
          const data = await response.json();
          if (!response.ok) throw new Error(data.message || "Could not search doctors");
          return data;
        })
        .then(data => active && setDirectory(data))
        .catch(error => {
          if (active && error.name !== "AbortError") setDirectoryError(error.message);
        })
        .finally(() => active && setDirectoryLoading(false));
    }, 220);
    return () => {
      active = false;
      window.clearTimeout(timeout);
      controller.abort();
    };
  }, [page, query, specialty, city, minFee, maxFee, minExperience, maxExperience, availableOn, sort, directoryPage]);

  useEffect(() => {
    localStorage.removeItem("mb-appts");
  }, []);

  useEffect(() => {
    if (!token) {
      setAppointments([]);
      setAppointmentsError(false);
      setAppointmentsLoading(false);
      return undefined;
    }
    let active = true;
    setAppointmentsLoading(true);
    setAppointmentsError(false);
    setAppointments([]);
    fetch(`${API}/api/appointments/my`, {
      headers: { Authorization: `Bearer ${token}` }
    })
      .then(async response => {
        const data = await response.json();
        if (!response.ok) throw new Error(data.message || "Could not load appointments");
        return data;
      })
      .then(rows => {
        if (!active) return;
        setAppointments(rows.map(a => ({
          id: a.id,
          reference: a.reference,
          doctor: a.doctorName,
          specialty: a.specialty,
          date: a.appointmentDate,
          time: a.appointmentTime,
          fee: a.fee,
          status: a.status === "CANCELLED" ? "Cancelled" : "Confirmed",
          reason: a.reason
        })));
      })
      .catch(() => active && setAppointmentsError(true))
      .finally(() => active && setAppointmentsLoading(false));
    return () => { active = false; };
  }, [token, appointmentsRetry]);

  useEffect(() => {
    if (!mobileOpen) return undefined;
    const previousOverflow = document.body.style.overflow;
    document.body.style.overflow = "hidden";
    const closeOnEscape = event => {
      if (event.key === "Escape") setMobileOpen(false);
    };
    document.addEventListener("keydown", closeOnEscape);
    return () => {
      document.body.style.overflow = previousOverflow;
      document.removeEventListener("keydown", closeOnEscape);
    };
  }, [mobileOpen]);

  useEffect(() => {
    if (!doctor || !date) {
      setBookedSlots([]);
      setSlotsError("");
      return;
    }
    let active = true;
    setLoadingSlots(true);
    setSlotsError("");
    fetch(`${API}/api/doctors/${doctor.id}/availability?date=${date}`)
      .then(response => {
        if (!response.ok) throw new Error("Could not check availability");
        return response.json();
      })
      .then(data => active && setBookedSlots(data.bookedSlots || []))
      .catch(() => {
        if (!active) return;
        setBookedSlots([]);
        setSlotsError("Availability could not be loaded. Please retry.");
      })
      .finally(() => active && setLoadingSlots(false));
    return () => { active = false; };
  }, [doctor, date]);

  function msg(message) {
    setToast(message);
    window.setTimeout(() => setToast(""), 3000);
  }

  function navigate(next) {
    setPage(next);
    setMobileOpen(false);
    window.scrollTo({ top: 0, behavior: "smooth" });
  }

  function logout() {
    ["mb-token", "mb-name", "mb-role", "mb-appts"].forEach(key => localStorage.removeItem(key));
    setToken("");
    setName("");
    setRole("PATIENT");
    setAppointments([]);
    setModal("");
    navigate("home");
    msg("Signed out");
  }

  async function submitAuth(event) {
    event.preventDefault();
    setAuthError("");
    const form = new FormData(event.currentTarget);
    try {
      const response = await fetch(`${API}/api/auth/${register ? "register" : "login"}`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          name: form.get("name"),
          email: form.get("email"),
          password: form.get("password")
        })
      });
      const data = await response.json();
      if (!response.ok) throw new Error(data.message || "Could not sign in");
      localStorage.setItem("mb-token", data.token);
      localStorage.setItem("mb-name", data.name);
      localStorage.setItem("mb-role", data.role);
      setToken(data.token);
      setName(data.name);
      setRole(data.role);
      setModal("");
      navigate(data.role === "ADMIN" ? "admin" : "home");
      msg(`Welcome, ${data.name}`);
    } catch (error) {
      setAuthError(error.message === "Failed to fetch"
        ? "The backend is not reachable."
        : error.message);
    }
  }

  async function book(event) {
    event.preventDefault();
    if (!signed) {
      setModal("login");
      return;
    }
    if (!date || !slot) {
      msg("Choose a date and available time");
      return;
    }
    try {
      const response = await fetch(rescheduleId
        ? `${API}/api/appointments/${rescheduleId}/reschedule`
        : `${API}/api/appointments`, {
        method: rescheduleId ? "PATCH" : "POST",
        headers: {
          "Content-Type": "application/json",
          Authorization: `Bearer ${token}`
        },
        body: JSON.stringify(rescheduleId
          ? { date, time: slot }
          : { doctorId: doctor.id, date, time: slot, reason })
      });
      const data = await response.json();
      if (!response.ok) throw new Error(data.message || "Booking failed");
      const updated = {
        id: data.id,
        reference: data.reference,
        doctor: data.doctorName,
        specialty: data.specialty,
        date: data.appointmentDate,
        time: data.appointmentTime,
        fee: data.fee,
        status: "Confirmed",
        reason: data.reason
      };
      setAppointments(items => rescheduleId
        ? items.map(item => item.id === data.id ? updated : item)
        : [updated, ...items]);
      setModal("");
      setDate("");
      setSlot("");
      setReason("");
      setRescheduleId(null);
      navigate("appointments");
      msg(rescheduleId ? "Appointment rescheduled" : "Appointment confirmed");
    } catch (error) {
      msg(error.message);
      if (error.message.toLowerCase().includes("already") && doctor && date) {
        setBookedSlots(items => [...items, slot]);
      }
    }
  }

  async function cancel(id) {
    try {
      const response = await fetch(`${API}/api/appointments/${id}/cancel`, {
        method: "PATCH",
        headers: { Authorization: `Bearer ${token}` }
      });
      if (!response.ok) throw new Error("Could not cancel this appointment");
      setAppointments(items => items.map(item =>
        item.id === id ? { ...item, status: "Cancelled" } : item
      ));
      msg("Appointment cancelled");
    } catch (error) {
      msg(error.message);
    }
  }

  async function addDoctor(event) {
    event.preventDefault();
    const form = event.currentTarget;
    const fields = new FormData(form);
    try {
      let image = "";
      const file = fields.get("image");
      if (file?.size) {
        const upload = new FormData();
        upload.append("file", file);
        const uploadResponse = await fetch(`${API}/api/admin/uploads`, {
          method: "POST",
          headers: { Authorization: `Bearer ${token}` },
          body: upload
        });
        const uploadData = await uploadResponse.json();
        if (!uploadResponse.ok) throw new Error(uploadData.message || "Image upload failed");
        image = uploadData.url;
      }
      const response = await fetch(`${API}/api/admin/doctors`, {
        method: "POST",
        headers: { "Content-Type": "application/json", Authorization: `Bearer ${token}` },
        body: JSON.stringify({
          name: fields.get("name"),
          specialty: fields.get("specialty"),
          experience: fields.get("experience"),
          fee: Number(fields.get("fee")),
          location: fields.get("location"),
          image,
          about: fields.get("about")
        })
      });
      const data = await response.json();
      if (!response.ok) throw new Error(data.message || "Could not add doctor");
      setDoctors(items => [...items, {
        id: data.id, name: data.name, specialty: data.specialty,
        experience: data.experience, fee: data.fee, location: data.location,
        image: data.image, about: data.about
      }]);
      form.reset();
      msg("Doctor added to the directory");
    } catch (error) {
      msg(error.message);
    }
  }

  async function removeDoctor(id, doctorName) {
    if (!window.confirm(`Remove ${doctorName}?`)) return;
    try {
      const response = await fetch(`${API}/api/admin/doctors/${id}`, {
        method: "DELETE",
        headers: { Authorization: `Bearer ${token}` }
      });
      if (!response.ok) throw new Error("Could not remove doctor");
      setDoctors(items => items.filter(item => item.id !== id));
      msg("Doctor removed");
    } catch (error) {
      msg(error.message);
    }
  }

  const specialties = ["All specialties", ...new Set(doctors.map(item => item.specialty).filter(Boolean))];

  function openBooking(selected) {
    setDoctor(selected);
    setSlot("");
    setDate("");
    setReason("");
    setRescheduleId(null);
    setModal("book");
  }

  function openReschedule(appointment) {
    const selected = doctors.find(item => item.name === appointment.doctor);
    if (!selected) {
      msg("Doctor details are not available. Please refresh and try again.");
      return;
    }
    setDoctor(selected);
    setRescheduleId(appointment.id);
    setDate(appointment.date);
    setSlot("");
    setModal("book");
  }

  const doctorCard = item => (
    <article className="doctor-card" key={item.id}>
      <button className="doctor-photo" onClick={() => { setDoctor(item); navigate("profile"); }}>
        <img src={photo(item.image, 620, 500)} alt={item.name} />
        <span><ShieldCheck size={14} /> Doctor profile</span>
      </button>
      <div className="doctor-card-body">
        <div className="doctor-card-top">
          <span className="specialty-pill">{item.specialty}</span>
          <span className="experience-label">{item.experience}</span>
        </div>
        <button className="doctor-name" onClick={() => { setDoctor(item); navigate("profile"); }}>
          {item.name}
        </button>
        <p>{item.experience}</p>
        <p className="location"><MapPin size={14} /> {item.location}</p>
        <div className="doctor-card-foot">
          <div><small>Consultation</small><strong>₹{item.fee}</strong></div>
          <button className="button button-primary button-small" onClick={() => openBooking(item)}>
            Book <ArrowRight size={15} />
          </button>
        </div>
      </div>
    </article>
  );

  return (
    <div className="app-shell">
      <header className={`topbar${mobileOpen ? " menu-open" : ""}`}>
        <button className="brand" onClick={() => navigate("home")} aria-label="MeddiBuddy home">
          <span className="brand-mark"><Heart size={19} fill="currentColor" /></span>
          <span>meddi<b>buddy</b></span>
        </button>
        <button className="menu-button" onClick={() => setMobileOpen(value => !value)}
          aria-label={mobileOpen ? "Close navigation menu" : "Open navigation menu"}
          aria-expanded={mobileOpen} aria-controls="mobile-navigation">
          {mobileOpen ? <X /> : <Menu />}
        </button>
        <nav className="nav desktop-nav" aria-label="Primary navigation">
          <button className={page === "home" ? "active" : ""} onClick={() => navigate("home")}>Overview</button>
          <button className={page === "doctors" ? "active" : ""} onClick={() => navigate("doctors")}>Find care</button>
          <button className={page === "appointments" ? "active" : ""} onClick={() => navigate("appointments")}>Appointments</button>
          {role === "ADMIN" && <button className={page === "admin" ? "active" : ""} onClick={() => navigate("admin")}>Admin</button>}
        </nav>
        <div className="top-actions">
          {signed ? (
            <>
              <button className="profile-button" onClick={() => setModal("login")}>
                <UserRound size={16} /> {name?.split(" ")[0]}
              </button>
              <button className="button button-ghost" onClick={logout}>Sign out</button>
            </>
          ) : (
            <>
              <button className="text-button" onClick={() => { setRegister(false); setModal("login"); }}>Sign in</button>
              <button className="button button-primary" onClick={() => { setRegister(true); setModal("login"); }}>
                Create account <ArrowRight size={16} />
              </button>
            </>
          )}
        </div>
      </header>
      {mobileOpen && <button className="mobile-nav-backdrop" onClick={() => setMobileOpen(false)} aria-label="Close navigation menu" />}
      <nav className={`mobile-drawer${mobileOpen ? " open" : ""}`} id="mobile-navigation"
        aria-label="Mobile navigation" aria-hidden={!mobileOpen} inert={!mobileOpen}>
          <div className="drawer-heading">
            <span>Menu</span>
            <button className="drawer-close" onClick={() => setMobileOpen(false)} aria-label="Close navigation menu"><X /></button>
          </div>
          <button className={page === "home" ? "active" : ""} onClick={() => navigate("home")}>Overview</button>
          <button className={page === "doctors" ? "active" : ""} onClick={() => navigate("doctors")}>Find care</button>
          <button className={page === "appointments" ? "active" : ""} onClick={() => navigate("appointments")}>Appointments</button>
          {role === "ADMIN" && <button className={page === "admin" ? "active" : ""} onClick={() => navigate("admin")}>Admin</button>}
          <div className="drawer-actions">
            {signed ? <>
              <button className="button button-ghost" onClick={() => { setModal("login"); setMobileOpen(false); }}>
                <UserRound size={16} /> {name?.split(" ")[0]}
              </button>
              <button className="button button-primary" onClick={logout}>Sign out</button>
            </> : <>
              <button className="button button-ghost" onClick={() => { setRegister(false); setModal("login"); setMobileOpen(false); }}>Sign in</button>
              <button className="button button-primary" onClick={() => { setRegister(true); setModal("login"); setMobileOpen(false); }}>
                Create account <ArrowRight size={16} />
              </button>
            </>}
          </div>
      </nav>

      {page === "home" && (
        <main>
          <section className="hero">
            <div className="hero-copy">
              <div className="eyebrow"><span /> Personal healthcare, simplified</div>
              <h1>Your care,<br /><em>one step closer.</em></h1>
              <p>Explore specialist profiles and reserve an appointment that fits your day.</p>
              <div className="hero-actions">
                <button className="button button-primary button-large" onClick={() => navigate("doctors")}>
                  Find a specialist <ArrowRight size={18} />
                </button>
                <div className="care-proof">
                  <div className="proof-avatars">
                    {doctors.slice(0, 3).map(item => <img key={item.id} src={photo(item.image, 80, 80)} alt="" />)}
                  </div>
                  <span><strong>Clear choices</strong><small>Compare care profiles</small></span>
                </div>
              </div>
            </div>
            <div className="hero-visual">
              <div className="visual-panel">
                <img src="https://images.unsplash.com/photo-1551076805-e1869033e561?auto=format&fit=crop&w=900&q=86" alt="Doctor with patient" />
              </div>
              <button
                className="floating-card booking-card"
                type="button"
                aria-label="Browse doctors and choose an available appointment time"
                onClick={() => navigate("doctors")}
              >
                <span className="floating-icon"><CalendarDays size={20} /></span>
                <div><strong>Next appointment</strong><small>Choose from live availability</small></div>
                <Check size={18} aria-hidden="true" />
              </button>
              <div className="floating-card rating-card">
                <strong><ShieldCheck size={22} /></strong>
                <span>Book with clarity</span>
              </div>
            </div>
          </section>

          <section className="care-search">
            <div>
              <small>SEARCH CARE</small>
              <label>
                <Search size={18} />
                <input value={query} onChange={event => { setQuery(event.target.value); setDirectoryPage(0); }} placeholder="Name, specialty or location" />
              </label>
            </div>
            <div>
              <small>SPECIALTY</small>
              <label>
                <Stethoscope size={18} />
                <select value={specialty} onChange={event => { setSpecialty(event.target.value); setDirectoryPage(0); }}>
                  {specialties.map(item => <option key={item}>{item}</option>)}
                </select>
              </label>
            </div>
            <button className="button button-primary" onClick={() => navigate("doctors")}>Search <ArrowRight size={16} /></button>
          </section>

          <section className="live-overview" aria-label="Live directory totals">
            <div>
              <strong>{stats ? <CountUp value={stats.doctorCount} /> : "—"}</strong>
              <span>{statsError ? "Totals unavailable" : stats ? "specialists listed" : "Loading totals"}</span>
            </div>
            <i />
            <div>
              <strong>{stats ? <CountUp value={stats.specialtyCount} /> : "—"}</strong>
              <span>{statsError ? "Totals unavailable" : stats ? "specialties represented" : "Loading totals"}</span>
            </div>
          </section>

          <section className="quick-specialties" aria-label="Explore specialties">
            <span>Explore by specialty</span>
            {specialties.slice(1).map(item => (
              <button key={item} onClick={() => { setSpecialty(item); setDirectoryPage(0); navigate("doctors"); }}>
                {item} <ArrowRight size={13} />
              </button>
            ))}
          </section>

          <section className="content-section">
            <div className="section-heading">
              <div><span>FEATURED SPECIALISTS</span><h2>Explore specialist profiles</h2></div>
              <button className="text-button" onClick={() => navigate("doctors")}>View all <ArrowRight size={16} /></button>
            </div>
            {loadingDoctors ? <div className="loading-grid">{[1,2,3].map(i => <div className="skeleton-card" key={i} />)}</div> :
              doctorError ? <div className="state-card">{doctorError}</div> :
              <div className="doctor-grid">{doctors.slice(0, 3).map(doctorCard)}</div>}
          </section>
        </main>
      )}

      {page === "doctors" && (
        <main className="page-container">
          <div className="page-heading">
            <div><span>FIND THE RIGHT CARE</span><h1>Specialists near you</h1></div>
            <p>Compare specialist profiles and choose an available appointment.</p>
          </div>
          <div className="directory-toolbar">
            <label><Search size={18} /><input value={query} onChange={event => { setQuery(event.target.value); setDirectoryPage(0); }} placeholder="Doctor, specialty or clinic" /></label>
            <select value={specialty} onChange={event => { setSpecialty(event.target.value); setDirectoryPage(0); }}>
              {specialties.map(item => <option key={item}>{item}</option>)}
            </select>
          </div>
          <div className="advanced-filters">
            <label>City or area<input value={city} onChange={event => { setCity(event.target.value); setDirectoryPage(0); }} placeholder="e.g. Bengaluru" /></label>
            <label>Minimum fee<input type="number" min="0" value={minFee} onChange={event => { setMinFee(event.target.value); setDirectoryPage(0); }} placeholder="₹" /></label>
            <label>Maximum fee<input type="number" min="0" value={maxFee} onChange={event => { setMaxFee(event.target.value); setDirectoryPage(0); }} placeholder="₹" /></label>
            <label>Experience from<input type="number" min="0" value={minExperience} onChange={event => { setMinExperience(event.target.value); setDirectoryPage(0); }} placeholder="Years" /></label>
            <label>Experience to<input type="number" min="0" value={maxExperience} onChange={event => { setMaxExperience(event.target.value); setDirectoryPage(0); }} placeholder="Years" /></label>
            <label>Available on<input type="date" min={new Date().toISOString().split("T")[0]} value={availableOn} onChange={event => { setAvailableOn(event.target.value); setDirectoryPage(0); }} /></label>
            <label>Sort by<select value={sort} onChange={event => { setSort(event.target.value); setDirectoryPage(0); }}>
              <option value="name">Name</option>
              <option value="fee_asc">Lowest fee</option>
              <option value="fee_desc">Highest fee</option>
              <option value="experience_desc">Most experience</option>
            </select></label>
            <button className="clear-filters" onClick={() => {
              setQuery("");
              setSpecialty("All specialties");
              setCity("");
              setMinFee("");
              setMaxFee("");
              setMinExperience("");
              setMaxExperience("");
              setAvailableOn("");
              setSort("name");
              setDirectoryPage(0);
            }}>Clear filters</button>
          </div>
          <div className="results-label">{directory.totalElements} specialist{directory.totalElements === 1 ? "" : "s"} found</div>
          {directoryLoading ? <div className="loading-grid">{[1,2,3].map(i => <div className="skeleton-card" key={i} />)}</div> :
            directoryError ? <div className="state-card">{directoryError}</div> :
            directory.items.length ? <>
              <div className="doctor-grid">{directory.items.map(doctorCard)}</div>
              {directory.totalPages > 1 && <div className="pagination">
                <button disabled={directoryPage === 0} onClick={() => setDirectoryPage(value => Math.max(0, value - 1))}>Previous</button>
                <span>Page {directory.page + 1} of {directory.totalPages}</span>
                <button disabled={directoryPage + 1 >= directory.totalPages} onClick={() => setDirectoryPage(value => value + 1)}>Next</button>
              </div>}
            </> : <div className="state-card"><Search size={28} /><h3>No matching specialists</h3><p>Try adjusting your filters.</p></div>}
        </main>
      )}

      {page === "profile" && doctor && (
        <main className="page-container profile-page">
          <button className="back-button" onClick={() => navigate("doctors")}>← Back to specialists</button>
          <article className="profile-panel">
            <img src={photo(doctor.image, 620, 720)} alt={doctor.name} />
            <div className="profile-details">
              <span className="specialty-pill">{doctor.specialty}</span>
              <h1>{doctor.name}</h1>
              <p className="profile-meta">{doctor.experience}</p>
              <p className="profile-about">{doctor.about}</p>
              <p className="location"><MapPin size={17} /> {doctor.location}</p>
              <div className="profile-footer">
                <div><small>Consultation</small><strong>₹{doctor.fee}</strong></div>
                <button className="button button-primary" onClick={() => openBooking(doctor)}>
                  Choose appointment <ArrowRight size={16} />
                </button>
              </div>
            </div>
          </article>
        </main>
      )}

      {page === "appointments" && (
        <main className="page-container">
          <div className="page-heading">
            <div><span>YOUR HEALTH JOURNEY</span><h1>Appointments</h1></div>
            <p>Review upcoming visits and manage existing bookings.</p>
          </div>
          {!signed ? (
            <div className="state-card">
              <CalendarDays size={30} /><h3>Sign in to view appointments</h3>
              <button className="button button-primary" onClick={() => { setRegister(false); setModal("login"); }}>Sign in</button>
            </div>
          ) : appointmentsLoading ? (
            <div className="state-card" role="status" aria-live="polite">
              <CalendarDays size={30} /><h3>Loading appointments</h3>
              <p>Your appointment list is being refreshed.</p>
            </div>
          ) : appointmentsError ? (
            <div className="state-card" role="alert">
              <CalendarDays size={30} /><h3>Appointments unavailable</h3>
              <p>We could not load your appointments. Check your connection and try again.</p>
              <button className="button button-primary" onClick={() => setAppointmentsRetry(value => value + 1)}>Retry</button>
            </div>
          ) : appointments.length === 0 ? (
            <div className="state-card">
              <CalendarDays size={30} /><h3>No appointments yet</h3>
              <p>Your confirmed visits will appear here.</p>
              <button className="button button-primary" onClick={() => navigate("doctors")}>Find a specialist</button>
            </div>
          ) : (
            <div className="appointment-list">
              {appointments.map(item => (
                <article className="appointment-row" key={item.id}>
                  <div className="appointment-date">
                    <strong>{new Date(`${item.date}T12:00:00`).toLocaleDateString("en-US", { day: "2-digit" })}</strong>
                    <span>{new Date(`${item.date}T12:00:00`).toLocaleDateString("en-US", { month: "short" })}</span>
                  </div>
                  <div className="appointment-info">
                    <strong>{item.doctor}</strong>
                    {item.reference && <span className="booking-reference">Ref {item.reference}</span>}
                    <span>{item.specialty} · ₹{item.fee}</span>
                    <small><CalendarDays size={14} /> {item.date} <Clock3 size={14} /> {item.time}</small>
                  </div>
                  <span className={`status ${item.status.toLowerCase()}`}>{item.status}</span>
                  {item.status !== "Cancelled" &&
                    <>
                      <button className="cancel-button" onClick={() => openReschedule(item)}>Reschedule</button>
                      <button className="cancel-button" onClick={() => {
                        if (window.confirm("Cancel this appointment?")) cancel(item.id);
                      }}>Cancel</button>
                    </>}
                </article>
              ))}
            </div>
          )}
        </main>
      )}

      {page === "admin" && role === "ADMIN" && (
        <main className="page-container admin-page">
          <div className="page-heading">
            <div><span>ADMIN WORKSPACE</span><h1>Manage care directory</h1></div>
            <p>Add or remove specialists published to the patient website.</p>
          </div>
          <div className="admin-layout">
            <form className="admin-form" onSubmit={addDoctor}>
              <h2>Add specialist</h2>
              <label>Name<input name="name" required placeholder="Dr. Maya Sharma" /></label>
              <label>Specialty
                <select name="specialty" required>
                  <option value="">Choose specialty</option>
                  {["Cardiologist","Dermatologist","Pediatrician","Orthopedic","Neurologist","Dentist","General Physician","Ophthalmologist","Other"].map(item => <option key={item}>{item}</option>)}
                </select>
              </label>
              <div className="form-grid">
                <label>Experience<input name="experience" required placeholder="8 years" /></label>
                <label>Fee (₹)<input name="fee" type="number" min="0" required placeholder="700" /></label>
              </div>
              <label>Location<input name="location" required placeholder="Indiranagar, Bengaluru" /></label>
              <label>Profile photo<input name="image" type="file" accept="image/jpeg,image/png,image/webp,image/gif" /></label>
              <label>About<textarea name="about" required placeholder="Care approach and areas of focus" /></label>
              <button className="button button-primary">Publish profile <ArrowRight size={16} /></button>
            </form>
            <section className="admin-directory">
              <div className="admin-directory-heading"><h2>Directory</h2><span>{doctors.length} profiles</span></div>
              {doctors.map(item => (
                <article className="admin-row" key={item.id}>
                  <img src={photo(item.image, 100, 100)} alt="" />
                  <div><strong>{item.name}</strong><span>{item.specialty} · ₹{item.fee}</span></div>
                  <button onClick={() => removeDoctor(item.id, item.name)}>Remove</button>
                </article>
              ))}
            </section>
          </div>
        </main>
      )}

      <footer>
        <button className="brand" onClick={() => navigate("home")}>
          <span className="brand-mark"><Heart size={16} fill="currentColor" /></span>
          <span>meddi<b>buddy</b></span>
        </button>
        <p>Thoughtful care, thoughtfully arranged.</p>
        <span>© 2026 MeddiBuddy</span>
      </footer>

      {modal === "login" && (
        <div className="modal-backdrop" onMouseDown={() => setModal("")}>
          <div className="modal auth-modal" onMouseDown={event => event.stopPropagation()}>
            <button className="modal-close" onClick={() => setModal("")}><X /></button>
            <span className="modal-kicker">MEDDIBUDDY ACCOUNT</span>
            <h2>{register ? "Create your account" : "Welcome back"}</h2>
            {signed ? (
              <div className="signed-view">
                <p>You are signed in as <strong>{name}</strong>.</p>
                <button className="button button-primary" onClick={() => { setModal(""); navigate("appointments"); }}>View appointments</button>
                <button className="text-button" onClick={logout}>Sign out</button>
              </div>
            ) : (
              <form onSubmit={submitAuth}>
                {register && <label>Full name<input name="name" required placeholder="Alex Morgan" /></label>}
                <label>Email address<input name="email" type="email" required placeholder="you@example.com" /></label>
                <label>Password<input name="password" type="password" minLength="8" required placeholder="At least 8 characters" /></label>
                {authError && <p className="form-error">{authError}</p>}
                <button className="button button-primary button-large">
                  {register ? "Create account" : "Sign in"} <ArrowRight size={16} />
                </button>
                <button type="button" className="auth-switch" onClick={() => { setRegister(value => !value); setAuthError(""); }}>
                  {register ? "Already have an account? Sign in" : "New here? Create a patient account"}
                </button>
              </form>
            )}
          </div>
        </div>
      )}

      {modal === "book" && doctor && (
        <div className="modal-backdrop" onMouseDown={() => setModal("")}>
          <div className="modal booking-modal" onMouseDown={event => event.stopPropagation()}>
            <button className="modal-close" onClick={() => setModal("")}><X /></button>
            <span className="modal-kicker">RESERVE A VISIT</span>
            <h2>{rescheduleId ? "Reschedule with" : "Book with"} {doctor.name}</h2>
            <p className="modal-subtitle">{doctor.specialty} · ₹{doctor.fee}</p>
            <form onSubmit={book}>
              <label>Appointment date
                <input type="date" min={new Date().toISOString().split("T")[0]} value={date}
                  onChange={event => { setDate(event.target.value); setSlot(""); }} required />
              </label>
              <div className="slot-heading">
                <span>Available times</span>
                {loadingSlots && <small>Checking availability…</small>}
              </div>
              {slotsError && <p className="form-error">{slotsError}</p>}
              <div className="slot-grid">
                {slots.map(time => {
                  const unavailable = bookedSlots.includes(time);
                  return (
                    <button type="button" key={time} disabled={unavailable || !date || loadingSlots || Boolean(slotsError)}
                      className={slot === time ? "selected" : ""}
                      onClick={() => setSlot(time)}>
                      {time}
                    </button>
                  );
                })}
              </div>
              {!rescheduleId && <label>Reason for visit <textarea value={reason} onChange={event => setReason(event.target.value)} placeholder="Optional" /></label>}
              <button className="button button-primary button-large">
                {rescheduleId ? "Save new appointment time" : "Confirm appointment"} <ArrowRight size={16} />
              </button>
            </form>
          </div>
        </div>
      )}

      {toast && <div className="toast"><Check size={17} /> {toast}</div>}
    </div>
  );
}

createRoot(document.getElementById("root")).render(<App />);
