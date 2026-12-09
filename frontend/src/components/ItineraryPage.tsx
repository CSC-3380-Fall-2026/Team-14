import { useEffect, useState } from 'react'
import type { ExampleItinerary } from '../itinerary'
import type { DailyForecast } from './WeatherForecast'
import './Pages.css'
import type { ItineraryMapResponse } from '../itinerary'


type Props = {
  itinerary: ExampleItinerary | null
  isSaved: boolean
  saveDisabled: boolean
  saveMessage: string
  data: ItineraryMapResponse | null
  onSave: () => void
  onRegenerate: () => void
}
type WeatherResult = {
  forecast: DailyForecast[]
  advice: Record<string,string>
}

export default function ItineraryPage({ itinerary, isSaved, saveDisabled, saveMessage, data, onSave, onRegenerate }: Props) {
  const preferences = itinerary?.preferences

  const [forecast, setForecast] = useState<DailyForecast[]>([])
  const [advice, setAdvice] = useState<Record<string,string>>({})
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')

  const latitude = preferences?.destination?.latitude
  const longitude = preferences?.destination?.longitude

  if (!data) {
    return <p>No itinerary loaded yet. Go back to the map to select a spot.</p>
  }

  useEffect(() => {
    setForecast([])
    setAdvice({})
    setError('')

    if (latitude == null || longitude == null) {
      setLoading(false)
      return

    }

  const controller = new AbortController()

  setLoading(true)

  async function loadWeather() {
    try {
      const query = new URLSearchParams({
      latitude: String(latitude),
      longitude: String(longitude)
    })

    const response = await fetch(
      `/api/weather/forecast?${query}`,
      { signal: controller.signal }
    )

    if (!response.ok) {
      throw new Error ('Weather service unavailable')
    }
    const result: WeatherResult = await response.json()

    if (!Array.isArray(result.forecast)) {
      throw new Error('Invalid weather response')
    }

    if (!controller.signal.aborted) {
      setForecast(result.forecast)
      setAdvice(result.advice ?? {})
    }

  } catch {
    if (!controller.signal.aborted) {
      setError('Unable to load weather forecast.')
    }
  } finally {
    if (!controller.signal.aborted) {
      setLoading(false)
    }
  }
}

void loadWeather()

return () => controller.abort()

  }, [latitude, longitude])
  return (
    <section className="content-page" aria-labelledby="page-title">
      <p className="eyebrow">Guest planning · example itinerary</p>
      <h1 id="page-title">Your itinerary</h1>
      {!itinerary || !preferences ? (
        <div className="page-panel"><h2>Start with your trip preferences</h2><p>Choose a destination and dates to generate an example plan.</p><a href="#/preferences">Set trip preferences</a></div>
      ) : (
        <>
          <span className="example-badge">Example plan</span>
          <p className="page-intro">These are generic activity ideas. Places, prices, opening hours, and availability have not been verified. Check the details before making travel plans.</p>
          <section className="page-panel" aria-labelledby="trip-snapshot"><h2 id="trip-snapshot">Trip snapshot</h2>
            <dl className="trip-summary">
              <div><dt>Destination</dt><dd>{preferences.destination ? preferences.destination.label
                ?? `${preferences.destination.latitude.toFixed(4)}, ${preferences.destination.longitude.toFixed(4)}` : 'No destination'}</dd></div>
              <div><dt>Dates</dt><dd>{preferences.startDate} – {preferences.endDate}</dd></div>
              <div><dt>Travelers</dt><dd>{preferences.travelers}</dd></div>
              <div><dt>Budget per traveler</dt><dd>{preferences.budget} {preferences.currency}</dd></div>
              <div><dt>Pace</dt><dd>{preferences.pace}</dd></div>
              <div><dt>Interests</dt><dd>{preferences.interests.length ? preferences.interests.join(', ') : 'No interests selected'}</dd></div>
              <div className="summary-notes"><dt>Notes</dt><dd>{preferences.notes || 'No notes added'}</dd></div>
            </dl>
            <p className="field-hint">Your budget is a planning preference. These ideas do not include cost estimates or a budget guarantee.</p>
          </section>
          <div className="itinerary-days">
            {itinerary.days.map((day, index) => { const dayWeather = forecast.find( weather => weather.date === day.date); const dayAdvice = advice[day.date]; return ( <section className="page-panel" key={day.date} aria-labelledby={`itinerary-day-${index}`}><h2 id={`itinerary-day-${index}`}>Day {index + 1} · <time dateTime={day.date}>{day.date}</time></h2> <div className="itinerary-weather"> <h3>Weather Forecast</h3> { loading ? (<p role ="status"> Loading weather forecast...</p> ) : error ? (<p role="alert">{error}</p> ) : dayWeather ? ( <> <p className = "itinerary-weather-condition"> {dayWeather.condition}</p> <div className="itinerary-weather-details"> <span> High: {dayWeather.highTemperature.toFixed(1)}°F</span> <span> Low: {dayWeather.lowTemperature.toFixed(1)}°F</span> <span> Precipitation: {dayWeather.precipitation.toFixed(2)} in </span> </div> {dayAdvice && (<p className="itinerary-weather-advice"><strong>Weather advisory: </strong>{dayAdvice}</p>)}</> ) : ( <p> Weather forecast is unavailable for this date </p> )} </div><ol className="activity-list">{day.activities.map((activity, activityIndex) => <li key={`${activityIndex}-${activity}`}>{activity}</li>)}</ol></section>)})}
          </div>
          <div className="page-actions"><button type="button" className="page-button" disabled={saveDisabled || isSaved} onClick={onSave}>Save on this browser</button><button type="button" className="page-button secondary" onClick={onRegenerate}>Regenerate example</button></div>
          <div className="page-status" role="status" aria-live="polite">{isSaved && <p>This plan is saved on this browser.</p>}{saveMessage && <p>{saveMessage}</p>}</div>
          <p className="field-hint">Regenerating creates a new current plan. Any previous plan you saved stays in My trips. Saving is limited to this browser and does not create an account.</p>
        </>
      )}
      <nav className="page-links" aria-label="Itinerary options"><a href="#/preferences">Edit preferences</a><a href="#/trips">My trips</a><a href="#/review">Write a review draft</a><a href="#/flights">Compare flight quotes</a></nav>
    </section>
  )
}
