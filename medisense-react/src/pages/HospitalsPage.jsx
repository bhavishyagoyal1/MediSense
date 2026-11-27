import { useEffect, useState, useCallback } from 'react';
import { Link } from 'react-router-dom';
import { useAppState } from '../context/AppContext';
import MediSenseAPI from '../services/api';

function getBadgeClass(badge) {
  if (!badge) return 'hospital-item__badge hospital-item__badge--default';
  if (badge.includes('Hospital')) return 'hospital-item__badge hospital-item__badge--trauma';
  if (badge.includes('Clinic')) return 'hospital-item__badge hospital-item__badge--specialty';
  return 'hospital-item__badge hospital-item__badge--default';
}

export default function HospitalsPage() {
  const { state, updateState } = useAppState();

  const [hospitals, setHospitals] = useState([]);
  const [selectedHospital, setSelectedHospital] = useState(null);
  const [isLoading, setIsLoading] = useState(false);
  const [errorMessage, setErrorMessage] = useState(null);
  const [locationStatus, setLocationStatus] = useState('Location not acquired');
  const [locationQuery, setLocationQuery] = useState('');
  const [selectedRadius, setSelectedRadius] = useState(10000); // 10 km default

  const fetchHospitals = useCallback(async ({ lat, lng, query, radius }) => {
    setIsLoading(true);
    setErrorMessage(null);

    try {
      const res = await MediSenseAPI.getNearbyHospitals({
        latitude: lat,
        longitude: lng,
        query: query,
        radius: radius,
      });

      if (res && res.data) {
        setHospitals(res.data);
        if (res.data.length > 0) {
          setSelectedHospital(res.data[0]);
          updateState({ selectedHospitalId: res.data[0].placeId });
        } else {
          setSelectedHospital(null);
        }
      }
    } catch (err) {
      setErrorMessage(
        err.message || 'Unable to retrieve healthcare facilities from the provider.'
      );
      setHospitals([]);
      setSelectedHospital(null);
    } finally {
      setIsLoading(false);
    }
  }, [updateState]);

  const requestBrowserLocation = () => {
    if (!navigator.geolocation) {
      setErrorMessage('Geolocation is not supported by your browser. Please enter your city or postal code below.');
      return;
    }

    setLocationStatus('Requesting browser location...');
    navigator.geolocation.getCurrentPosition(
      (pos) => {
        const lat = pos.coords.latitude;
        const lng = pos.coords.longitude;
        setLocationStatus(`Detected: ${lat.toFixed(4)}°, ${lng.toFixed(4)}°`);
        fetchHospitals({ lat, lng, radius: selectedRadius });
      },
      (err) => {
        let msg = 'Location permission denied by browser. Please type your city or address below to find care.';
        if (err.code === err.POSITION_UNAVAILABLE) {
          msg = 'Location information is currently unavailable from your device. Please enter your city manually.';
        } else if (err.code === err.TIMEOUT) {
          msg = 'Location request timed out. Please enter your location manually.';
        }
        setLocationStatus('Location permission denied');
        setErrorMessage(msg);
      },
      { timeout: 8000, enableHighAccuracy: true }
    );
  };

  const handleManualSearch = (e) => {
    e.preventDefault();
    if (!locationQuery || !locationQuery.trim()) {
      setErrorMessage('Please enter a city, postal code, or address.');
      return;
    }
    setLocationStatus(`Location: "${locationQuery.trim()}"`);
    fetchHospitals({ query: locationQuery.trim(), radius: selectedRadius });
  };

  useEffect(() => {
    // Attempt location on mount
    requestBrowserLocation();
  }, []); // eslint-disable-line react-hooks/exhaustive-deps

  const triggerDirections = (hospital) => {
    if (hospital.directionsUrl) {
      window.open(hospital.directionsUrl, '_blank', 'noopener,noreferrer');
    } else {
      const q = encodeURIComponent(`${hospital.name}, ${hospital.address}`);
      window.open(`https://www.google.com/maps/search/?api=1&query=${q}`, '_blank', 'noopener,noreferrer');
    }
  };

  return (
    <div className="app-fade-in">
      {/* Context Banner */}
      {state.arrivedFromAssessment && state.assessmentResult && (
        <div className="context-banner">
          <div className="context-banner__content">
            <div className="context-banner__icon">
              <svg fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth="2">
                <path strokeLinecap="round" strokeLinejoin="round" d="M9 12.75L11.25 15 15 9.75M21 12a9 9 0 11-18 0 9 9 0 0118 0z" />
              </svg>
            </div>
            <p className="context-banner__text">
              <strong>Assessment Context Active:</strong> Triage urgency: <strong>{state.assessmentResult.triage?.levelLabel || 'Review Required'}</strong>. Ref {state.assessmentResult.referenceId}.
            </p>
          </div>
          <Link to="/results" className="context-banner__link">← View Results</Link>
        </div>
      )}

      {/* Page Header */}
      <div className="hospitals-header">
        <div className="hospitals-header__bar">
          <div className="hospitals-header__left">
            <span className="status-dot__circle status-dot__circle--primary"></span>
            <span>Live Healthcare Provider Integration</span>
          </div>
          <div className="hospitals-header__right">
            Provider: <strong>OpenStreetMap (Free)</strong>
          </div>
        </div>
        <h1>Find care nearby</h1>
        <p>Locate accredited clinics, outpatient hospitals, and emergency units near your actual location using real-time provider discovery.</p>
      </div>

      {/* Filter & Location Toolbar */}
      <div className="filter-toolbar" style={{ flexDirection: 'column', gap: '0.75rem', alignItems: 'stretch' }}>
        <div style={{ display: 'flex', flexWrap: 'wrap', justifyContent: 'space-between', alignItems: 'center', gap: '0.75rem' }}>
          <div className="filter-toolbar__location">
            <svg fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth="2">
              <path strokeLinecap="round" strokeLinejoin="round" d="M15 10.5a3 3 0 11-6 0 3 3 0 016 0z" />
              <path strokeLinecap="round" strokeLinejoin="round" d="M19.5 10.5c0 7.142-7.5 11.25-7.5 11.25S4.5 17.642 4.5 10.5a7.5 7.5 0 1115 0z" />
            </svg>
            <span>{locationStatus}</span>
            <button
              id="precise-location-btn"
              type="button"
              className="filter-toolbar__location-btn"
              onClick={requestBrowserLocation}
            >
              Use GPS location
            </button>
          </div>

          {/* Radius selector */}
          <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
            <label htmlFor="radius-select" style={{ fontSize: '13px', color: '#4A5568' }}>Search radius:</label>
            <select
              id="radius-select"
              className="select"
              style={{ width: 'auto', padding: '4px 10px', fontSize: '13px' }}
              value={selectedRadius}
              onChange={(e) => {
                const r = parseInt(e.target.value, 10);
                setSelectedRadius(r);
                if (locationQuery) {
                  fetchHospitals({ query: locationQuery, radius: r });
                } else {
                  requestBrowserLocation();
                }
              }}
            >
              <option value="5000">5 km</option>
              <option value="10000">10 km</option>
              <option value="25000">25 km</option>
              <option value="50000">50 km</option>
            </select>
          </div>
        </div>

        {/* Manual Location Form */}
        <form onSubmit={handleManualSearch} style={{ display: 'flex', gap: '0.5rem', width: '100%' }}>
          <input
            id="manual-location-input"
            type="text"
            className="textarea"
            style={{ minHeight: 'auto', height: '40px', padding: '8px 12px', flex: 1 }}
            placeholder="Or enter city, postal code, or address (e.g. Mathura, Delhi, Mumbai)..."
            value={locationQuery}
            onChange={(e) => setLocationQuery(e.target.value)}
          />
          <button id="search-location-btn" type="submit" className="btn-primary" style={{ padding: '0 20px', height: '40px' }}>
            Search
          </button>
        </form>
      </div>

      {/* Error alert */}
      {errorMessage && (
        <div className="validation-alert" style={{ background: '#FDF2E9', borderColor: '#FADBD8', color: '#B03A2E', margin: '1rem 0' }} role="alert">
          <svg fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth="2">
            <path strokeLinecap="round" strokeLinejoin="round" d="M12 9v3.75m9-.75a9 9 0 11-18 0 9 9 0 0118 0zm-9 3.75h.008v.008H12v-.008z" />
          </svg>
          <div style={{ flex: 1 }}>
            <strong>Healthcare Provider Notice: </strong>
            <span>{errorMessage}</span>
          </div>
        </div>
      )}

      {/* Loading state */}
      {isLoading && (
        <div style={{ textAlign: 'center', padding: '3rem 1rem' }}>
          <div className="loading__icon loading-pulse" style={{ margin: '0 auto 1rem' }}>
            <svg fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth="2">
              <path strokeLinecap="round" strokeLinejoin="round" d="M12 4.5v15m7.5-7.5h-15" />
            </svg>
          </div>
          <p style={{ color: '#4A5568' }}>Querying OpenStreetMap for nearby healthcare facilities...</p>
        </div>
      )}

      {/* Two-column layout */}
      {!isLoading && (
        <div className="hospitals-layout">
          {/* Facilities Directory */}
          <div className="hospital-directory">
            <div className="hospital-directory__header">
              <h2 className="hospital-directory__title">Facilities directory</h2>
              <span className="hospital-directory__count">
                {hospitals.length} {hospitals.length === 1 ? 'facility' : 'facilities'} found
              </span>
            </div>

            {hospitals.length === 0 && !errorMessage && (
              <div style={{ padding: '2rem 1rem', textAlign: 'center', color: '#718096' }}>
                <p>No facilities located in this search area. Try searching for a specific city name above or expanding the radius.</p>
              </div>
            )}

            <div>
              {hospitals.map((h) => {
                const isSelected = selectedHospital && selectedHospital.placeId === h.placeId;
                return (
                  <div
                    key={h.placeId}
                    id={`hospital-item-${h.placeId}`}
                    className={`hospital-item ${isSelected ? 'hospital-item--selected' : ''}`}
                    onClick={() => {
                      setSelectedHospital(h);
                      updateState({ selectedHospitalId: h.placeId });
                    }}
                  >
                    <div className="hospital-item__top">
                      <div>
                        <div className="hospital-item__badges">
                          <span className={getBadgeClass(h.badge)}>{h.badge}</span>
                          <span className="hospital-item__status">{h.statusText}</span>
                        </div>
                        <h3 className="hospital-item__name">{h.name}</h3>
                      </div>
                      <div className="hospital-item__right">
                        {h.distanceText && (
                          <span className="hospital-item__distance">{h.distanceText}</span>
                        )}
                        {h.rating != null && (
                          <div className="hospital-item__rating">
                            <span>★ {h.rating.toFixed(1)}</span>
                            {h.userRatingsTotal != null && (
                              <span className="hospital-item__reviews">({h.userRatingsTotal})</span>
                            )}
                          </div>
                        )}
                      </div>
                    </div>

                    <p className="hospital-item__address">
                      <svg fill="none" viewBox="0 0 24 24" stroke="currentColor">
                        <path strokeLinecap="round" strokeLinejoin="round" strokeWidth="2" d="M15 10.5a3 3 0 11-6 0 3 3 0 016 0z" />
                        <path strokeLinecap="round" strokeLinejoin="round" d="M19.5 10.5c0 7.142-7.5 11.25-7.5 11.25S4.5 17.642 4.5 10.5a7.5 7.5 0 1115 0z" />
                      </svg>
                      {h.address || 'Address unlisted by provider'}
                    </p>

                    <div className="hospital-item__actions">
                      <button
                        type="button"
                        className="btn-directions"
                        onClick={(e) => {
                          e.stopPropagation();
                          triggerDirections(h);
                        }}
                      >
                        <span>Get Directions</span>
                        <svg fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth="2.5">
                          <path strokeLinecap="round" strokeLinejoin="round" d="M4.5 19.5l15-15m0 0H8.25m11.25 0v11.25" />
                        </svg>
                      </button>
                      <button
                        type="button"
                        className="btn-view-map"
                        onClick={(e) => {
                          e.stopPropagation();
                          setSelectedHospital(h);
                          updateState({ selectedHospitalId: h.placeId });
                        }}
                      >
                        {isSelected ? 'Viewing Facility' : 'View Facility'}
                      </button>
                    </div>
                  </div>
                );
              })}
            </div>
          </div>

          {/* Facility Details Panel (Replacing fake mock road map) */}
          <div className="map-panel">
            {selectedHospital ? (
              <div className="map-view" style={{ minHeight: '380px', display: 'flex', flexDirection: 'column', justifyContent: 'space-between', padding: '1.5rem', background: '#FFFFFF', border: '1px solid #E2E8F0', borderRadius: '12px' }}>
                <div>
                  <div className="map-view__header" style={{ marginBottom: '1.25rem' }}>
                    <div className="map-view__badge">
                      <span className="map-view__badge-dot"></span>
                      <span>Verified Provider Details</span>
                    </div>
                    {selectedHospital.distanceText && (
                      <span style={{ fontSize: '12px', fontWeight: '600', color: 'var(--color-primary)' }}>
                        {selectedHospital.distanceText}
                      </span>
                    )}
                  </div>

                  <h3 style={{ fontSize: '1.35rem', color: '#1A202C', margin: '0 0 0.5rem 0' }}>
                    {selectedHospital.name}
                  </h3>
                  <p style={{ color: '#4A5568', fontSize: '14px', margin: '0 0 1rem 0' }}>
                    {selectedHospital.address}
                  </p>

                  <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '0.75rem', marginBottom: '1.25rem' }}>
                    <div style={{ background: '#F7FAFC', padding: '10px 12px', borderRadius: '8px' }}>
                      <span style={{ fontSize: '11px', color: '#718096', textTransform: 'uppercase', display: 'block' }}>Operational Status</span>
                      <strong style={{ color: selectedHospital.openNow ? '#22543d' : '#4A5568', fontSize: '13px' }}>
                        {selectedHospital.statusText}
                      </strong>
                    </div>

                    <div style={{ background: '#F7FAFC', padding: '10px 12px', borderRadius: '8px' }}>
                      <span style={{ fontSize: '11px', color: '#718096', textTransform: 'uppercase', display: 'block' }}>Provider Category</span>
                      <strong style={{ color: '#1A202C', fontSize: '13px' }}>
                        {selectedHospital.badge || 'Healthcare Facility'}
                      </strong>
                    </div>

                    {selectedHospital.rating != null && (
                      <div style={{ background: '#F7FAFC', padding: '10px 12px', borderRadius: '8px' }}>
                        <span style={{ fontSize: '11px', color: '#718096', textTransform: 'uppercase', display: 'block' }}>Rating</span>
                        <strong style={{ color: '#B7791F', fontSize: '13px' }}>
                          ★ {selectedHospital.rating.toFixed(1)} {selectedHospital.userRatingsTotal ? `(${selectedHospital.userRatingsTotal} reviews)` : ''}
                        </strong>
                      </div>
                    )}

                    {selectedHospital.latitude != null && (
                      <div style={{ background: '#F7FAFC', padding: '10px 12px', borderRadius: '8px' }}>
                        <span style={{ fontSize: '11px', color: '#718096', textTransform: 'uppercase', display: 'block' }}>Coordinates</span>
                        <strong style={{ color: '#4A5568', fontSize: '12px' }}>
                          {selectedHospital.latitude.toFixed(3)}°, {selectedHospital.longitude.toFixed(3)}°
                        </strong>
                      </div>
                    )}
                  </div>
                </div>

                <div>
                  <button
                    type="button"
                    className="btn-primary btn-primary--full"
                    onClick={() => triggerDirections(selectedHospital)}
                    style={{ marginBottom: '0.75rem' }}
                  >
                    <span>Open in Maps</span>
                    <svg fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth="2.2">
                      <path strokeLinecap="round" strokeLinejoin="round" d="M13.5 4.5L21 12m0 0l-7.5 7.5M21 12H3" />
                    </svg>
                  </button>

                  <div className="map-view__footer" style={{ borderTop: '1px solid #EDF2F7', paddingTop: '0.75rem' }}>
                    <div className="map-view__footer-left">
                      <svg fill="none" viewBox="0 0 24 24" stroke="currentColor">
                        <path strokeLinecap="round" strokeLinejoin="round" strokeWidth="2" d="M12 8v4l3 3m6-3a9 9 0 11-18 0 9 9 0 0118 0z" />
                      </svg>
                      <span>Straight-line distance calculated from search origin</span>
                    </div>
                  </div>
                </div>
              </div>
            ) : (
              <div className="map-view" style={{ minHeight: '380px', display: 'flex', alignItems: 'center', justifyContent: 'center', padding: '2rem', textAlign: 'center', color: '#718096', background: '#F7FAFC' }}>
                <div>
                  <p>Select a facility from the directory to review details and launch live navigation.</p>
                </div>
              </div>
            )}

            {/* Emergency Dispatch Notice */}
            <div className="dispatch-alert">
              <svg fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth="2">
                <path strokeLinecap="round" strokeLinejoin="round" d="M9 12.75L11.25 15 15 9.75m-3-7.036A11.959 11.959 0 013.598 6 11.99 11.99 0 003 9.749c0 5.592 3.824 10.29 9 11.623 5.176-1.332 9-6.03 9-11.622 0-1.31-.21-2.571-.598-3.751h-.152c-3.196 0-6.1-1.248-8.25-3.285z" />
              </svg>
              <span>For critical emergencies requiring immediate ambulance transport, call 108 or 112 directly. Do not wait for online directory confirmations.</span>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
