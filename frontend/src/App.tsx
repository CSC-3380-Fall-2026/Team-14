import { useCallback, useEffect, useReducer, useRef, useState } from 'react'
import HomePage from './components/HomePage'
import LoginPage from './components/LoginPage'
import SiteNavigation from './components/SiteNavigation'
import SignupPage from './components/SignupPage'
import MyTripsPage from './components/MyTripsPage'
import ItineraryPage from './components/ItineraryPage'
import ReviewPage from './components/ReviewPage'
import FlightsPage from './components/FlightsPage'
import { resolvePage } from './navigation'
import './App.css'
import TripPreferences from './TripPreferences'
import { createTripDraft, tripDraftReducer, type Destination, type TripPreferencesData } from './tripDraft'
import { copyTripDraft, generateExampleItinerary, type ExampleItinerary } from './itinerary'
import type { ReviewFields } from './accountValidation'
import type { FlightQuote } from './flightComparison'
import './components/Pages.css'
import type { ItineraryMapResponse } from './itinerary'
import { MAX_SAVED_TRIPS, readSavedTrips, writeSavedTrips, type SavedTrip } from './savedTrips'


function readBrowserTrips() {
  try { return readSavedTrips(window.localStorage) } catch {
    return { trips: [] as SavedTrip[], error: 'Browser storage is unavailable. Saved trips could not be read.' }
  }
}

function persistTrips(trips: SavedTrip[]) {
  try { return writeSavedTrips(window.localStorage, trips) } catch {
    return 'Could not save this change. Browser storage is unavailable.'
  }
}

export interface TripPreferencesPayload {
  startDate?: string
  endDate?: string
  travelers?: string
  budget?: string
  interests?: string[]
  pace?: string
}

export interface GenerateItineraryPayload extends TripPreferencesPayload {
  latitude: number
  longitude: number
  homeAirport: string
}

type PlanStatus = {
  destination: Destination
  state: 'sending' | 'failed'
}

function App() {
  const [page, setPage] = useState(() => resolvePage(window.location.hash))
  const [draft, dispatch] = useReducer(tripDraftReducer, undefined, createTripDraft)
  const [savedState, setSavedState] = useState(readBrowserTrips)
  const [itinerary, setItinerary] = useState<ExampleItinerary | null>(null)
  const [saveMessage, setSaveMessage] = useState('')
  const [tripsStatus, setTripsStatus] = useState('')
  const [planningError, setPlanningError] = useState('')
  const [reviewDraft, setReviewDraft] = useState<ReviewFields>({ subject: '', rating: '', text: '' })
  const [reviewSaved, setReviewSaved] = useState(false)
  const [quotes, setQuotes] = useState<FlightQuote[]>([])
  const mainContent = useRef<HTMLElement>(null)
  const previousPage = useRef(page)
  const [itineraryData, setItineraryData] = useState<ItineraryMapResponse | null>(null)
  const [planStatus, setPlanStatus] = useState<PlanStatus | null>(null)
  const planRequest = useRef<AbortController | null>(null)
  const [homeAirport, setHomeAirport] = useState('')



  const changeDestination = useCallback((destination: Destination | null) => {
    dispatch({ type: 'destinationSelected', destination })
  }, [])
  const changePreferences = useCallback((changes: Partial<TripPreferencesData>) => {
    dispatch({ type: 'preferencesChanged', changes })
    setPlanningError('')
  }, [])

  async function handlePlanTrip(prefs?: TripPreferencesPayload) {
    const activeDestination = draft.destination

    if (!activeDestination || planRequest.current) return

    const request = new AbortController()
    planRequest.current = request
    setPlanStatus({ destination: activeDestination, state: 'sending' })
    setPlanningError('')
    const timeout = window.setTimeout(() => request.abort(), 45000)

    try {
      const response = await fetch('/api/itinerary/preferences', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          latitude: activeDestination.latitude,
          longitude: activeDestination.longitude,
          homeAirport: (draft.homeAirport ?? '').trim().toUpperCase(),
          ...prefs,
        }),
        signal: request.signal,
      })

      if (!response.ok) {
  const problem = await response.json().catch(() => null)

  throw new Error(
    typeof problem?.error === 'string'
      ? problem.error
      : `Could not generate the itinerary (HTTP ${response.status}).`
  )
}

      const data: ItineraryMapResponse = await response.json()

      if (planRequest.current === request) {
        setItineraryData(data)
        setPlanStatus(null)
        window.location.hash = '#/itinerary'
      }
    } catch (error){
      if (planRequest.current === request) {
        setPlanStatus({ destination: activeDestination, state: 'failed' })
        setPlanningError(error instanceof Error ? error.message : 'Trip lookup failed')
      }
    } finally {
      window.clearTimeout(timeout)
      if (planRequest.current === request) {
        planRequest.current = null
      }
    }
    }


  function saveTrip() {
    if (!itineraryData || !draft.destination || savedState.error) return

    const latest = readBrowserTrips()
    if (latest.error) { setSavedState(latest); setSaveMessage(latest.error); return }

    const days = itineraryData.places?.days ?? []
    const startDate = draft.startDate || days[0]?.date || '2026-01-01'
    const endDate = draft.endDate || days[days.length - 1]?.date || startDate
    const tripId = `${itineraryData.places.hotel}-${startDate}-${endDate}`

    if (latest.trips.some(trip => trip.id === tripId)) {
      setSavedState(latest)
      setSaveMessage('This plan is already saved on this browser.')
      return
    }
    if (latest.trips.length >= MAX_SAVED_TRIPS) {
      setSaveMessage(`You have ${MAX_SAVED_TRIPS} saved plans. Delete one in My trips before saving another.`)
      return
    }

    const newSavedTrip: SavedTrip = {
      id: tripId,
      createdAt: new Date().toISOString(),
      preferences: copyTripDraft({ ...draft, startDate, endDate }),
      data: itineraryData,
    }

    const trips = [newSavedTrip, ...latest.trips]
    const error = persistTrips(trips)
    setSaveMessage(error ?? 'Saved on this browser. Open My trips to find it again.')
    if (!error) { setSavedState({ trips, error: null }); setTripsStatus('') }
  }



  function deleteTrip(id: string) {
    const latest = readBrowserTrips()
    if (latest.error) { setSavedState(latest); return }
    const trips = latest.trips.filter(trip => trip.id !== id)
    const error = persistTrips(trips)
    setTripsStatus(error ?? 'Saved plan deleted from this browser.')
    if (!error) {
      setSavedState({ trips, error: null })
      setSaveMessage('')
    }
  }

  function resetSavedTrips() {
    const error = persistTrips([])
    setTripsStatus(error ?? 'Saved trip data cleared on this browser.')
    if (!error) {
      setSavedState({ trips: [], error: null })
      setSaveMessage('')
    }
  }

  useEffect(() => {
    function handleHashChange() {
      setPage(resolvePage(window.location.hash))
    }

    window.addEventListener('hashchange', handleHashChange)
    return () => window.removeEventListener('hashchange', handleHashChange)
  }, [])

  useEffect(() => {
    document.title = {
      home: 'GeauxTravel',
      login: 'Log in | GeauxTravel',
      preferences: 'Trip preferences | GeauxTravel',
      signup: 'Create an account | GeauxTravel',
      trips: 'My trips | GeauxTravel',
      itinerary: 'Your itinerary | GeauxTravel',
      review: 'Write a review | GeauxTravel',
      flights: 'Compare flights | GeauxTravel',
    }[page]

    if (previousPage.current !== page) {
      mainContent.current?.focus()
      mainContent.current?.scrollIntoView({ block: 'start' })
      previousPage.current = page
    }
  }, [page])

  return (
    <div className="site">
      <a
        className="skip-link"
        href="#main-content"
        onClick={(event) => {
          event.preventDefault()
          mainContent.current?.focus()
          mainContent.current?.scrollIntoView()
        }}
      >
        Skip to content
      </a>
      <SiteNavigation
        key={page}
        page={page}
        onCurrentPageNavigate={() => mainContent.current?.focus()}
      />
      <main
        ref={mainContent}
        id="main-content"
        className={page}
        tabIndex={-1}
        aria-labelledby="page-title"
      >
        {page === 'login' ? <LoginPage /> : page === 'signup' ? <SignupPage />
          : page === 'trips' ? <MyTripsPage trips={savedState.trips} storageError={savedState.error} status={tripsStatus}
            onOpen={trip => {
              const { destination, ...preferences } = copyTripDraft(trip.preferences)
              dispatch({ type: 'destinationSelected', destination })
              dispatch({ type: 'preferencesChanged', changes: preferences })
              setItineraryData(trip.data); setSaveMessage(''); window.location.hash = '#/itinerary'
            }}
            onDelete={deleteTrip} onReset={resetSavedTrips} />
          : page === 'itinerary' ? <ItineraryPage destination={draft.destination}
                                                  isSaved={!!itineraryData && savedState.trips.some(trip => trip.data.places.hotel === itineraryData.places.hotel && trip.data.places.days[0]?.date === itineraryData.places.days[0]?.date)}
                                                  saveDisabled={savedState.error !== null}
                                                  saveMessage={saveMessage || savedState.error || ''}
                                                  data={itineraryData}
                                                  onSave={saveTrip}
                                                  onRegenerate={() => {
                                                    if (draft.destination) {
                                                      void handlePlanTrip({
                                                        startDate: draft.startDate,
                                                        endDate: draft.endDate,
                                                        budget: draft.budget,
                                                        travelers: draft.travelers,
                                                        interests: draft.interests,
                                                        pace: draft.pace,
                                                      })
                                                    } else if (itinerary) {
                                                      setItinerary(generateExampleItinerary(itinerary.preferences))
                                                      setSaveMessage('')
                                                    }
                                                  }} />
          : page === 'review' ? <ReviewPage draft={reviewDraft} saved={reviewSaved}
            onChange={changes => { setReviewDraft(current => ({ ...current, ...changes })); setReviewSaved(false) }}
            onSave={() => setReviewSaved(true)} onClear={() => { setReviewDraft({ subject: '', rating: '', text: '' }); setReviewSaved(false) }} />
          : page === 'flights' ? <FlightsPage quotes={quotes} onQuotesChange={setQuotes} />
          : page === 'preferences' ? (
          <section aria-labelledby="page-title">
            <h1 id="page-title">Plan your trip</h1>
            <p className="preferences-intro">Choose your dates, budget, and interests.</p>
            <TripPreferences draft={draft}
                             homeAirport={homeAirport}
                             onHomeAirportChange={setHomeAirport}
                             onPreferencesChange={changePreferences}
                             isSending={planStatus?.state === 'sending'}
                             planningError={planningError}
                             onPreview={() =>
                                 void handlePlanTrip({
                                   startDate: draft.startDate,
                                   endDate: draft.endDate,
                                   budget: draft.budget,
                                   travelers: draft.travelers,
                                   interests: draft.interests,
                                   pace: draft.pace,
                                 })
                             }
            />
            <a className="return-home" href="#/">Back to the map</a>
          </section>
        ) : <HomePage         destination={draft.destination}

                              
                              onDestinationChange={changeDestination} homeAirport={draft.homeAirport ?? ''} onHomeAirportChange={airport =>
          changePreferences({ homeAirport: airport })
        }
      />}
      </main>
    </div>
  )
}

export default App
