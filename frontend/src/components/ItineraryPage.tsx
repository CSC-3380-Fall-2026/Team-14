import { useEffect, useState } from 'react'
import type { DailyForecast } from './WeatherForecast'
import './Pages.css'
import type { ItineraryMapResponse, DaySchedule} from '../itinerary'
import type {Destination} from "../tripDraft.ts";

type Props = {
  destination: Destination | null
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

interface FlightLeg {
  airline: string
  flightNumber: string
  travelClass: string
  departure: string
  arrival: string
  duration: string | number
  layover?: string
}

function extractFlightLegs(
    flight: Record<string, string | number>,
    prefix: 'outbound' | 'return'
): FlightLeg[] {
  const legs: FlightLeg[] = []
  let i = 0

  while (flight[`${prefix}_airline${i}`] || flight[`${prefix}_flight_number${i}`]) {
    const rawLayover = flight[`${prefix}_layover_details${i}`]
    legs.push({
      airline: String(flight[`${prefix}_airline${i}`] ?? ''),
      flightNumber: String(flight[`${prefix}_flight_number${i}`] ?? ''),
      travelClass: String(flight[`${prefix}_travel_class${i}`] ?? ''),
      departure: String(flight[`${prefix}_departure_details${i}`] ?? ''),
      arrival: String(flight[`${prefix}_arrival_details${i}`] ?? ''),
      duration: flight[`${prefix}_duration${i}`] ?? '',
      layover: rawLayover ? String(rawLayover) : undefined,
    })
    i++
  }

  return legs
}

export default function ItineraryPage({  destination, isSaved, saveDisabled, saveMessage, data, onSave, onRegenerate }: Props) {

  const [forecast, setForecast] = useState<DailyForecast[]>([])
  const [advice, setAdvice] = useState<Record<string,string>>({})
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')

  const latitude = destination?.latitude
  const longitude = destination?.longitude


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
      throw new Error ('Weather service !unavailable')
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

return () => controller.abort() }, [latitude, longitude])

  if (!data) {
    return (
        <section className="content-page" aria-labelledby="page-title">
          <h1 id="page-title">Your itinerary</h1>
          <div className="page-panel">
            <h2>No itinerary loaded yet</h2>
            <p>Select a destination on the map to generate your trip plan.</p>
            <a href="#/">Back to the map</a>
          </div>
        </section>
    )
  }

  const { flight, places } = data
  const outboundLegs = extractFlightLegs(flight, 'outbound')
  const returnLegs = extractFlightLegs(flight, 'return')
  const days: DaySchedule[] = places?.days ?? []
  const startDate = days[0]?.date ?? ''
  const endDate = days[days.length - 1]?.date ?? ''

  return (
      <section className="content-page" aria-labelledby="page-title">
        <p className="eyebrow">Generated trip plan</p>
        <h1 id="page-title">Your itinerary</h1>

        <section className="page-panel" aria-labelledby="trip-snapshot">
          <h2 id="trip-snapshot">Trip &amp; Flight Summary</h2>
          <dl className="trip-summary">
            <div>
              <dt>Destination</dt>
              <dd>
                {destination
                    ? destination.label ?? `${destination.latitude.toFixed(4)}, ${destination.longitude.toFixed(4)}`
                    : 'No destination'}
              </dd>
            </div>
            <div>
              <dt>Dates</dt>
              <dd>{startDate && endDate ? `${startDate} – ${endDate}` : 'Dates unavailable'}</dd>
            </div>
            <div>
              <dt>Hotel</dt>
              <dd>{places.hotel || 'No hotel selected'} ({places.hotelStatus})</dd>
            </div>
            <div>
              <dt>Outbound Flight</dt>
              <dd>
                {flight.outbound_airline0} ({flight.outbound_flight_number0})
              </dd>
            </div>
            <div>
              <dt>Return Flight</dt>
              <dd>
                {flight.return_airline0} ({flight.return_flight_number0})
              </dd>
            </div>
          </dl>
        </section>

        <section className="page-panel" aria-labelledby="flight-details">
          <h2 id="flight-details">Flight Details!</h2>

          {/* Outbound */}
          <h3>
            Outbound Flight · ${flight.outbound_price} (Total: {flight.outbound_total_duration} mins)
          </h3>
          <ol className="activity-list">
            {outboundLegs.map((leg, idx) => (
                <li key={`outbound-${idx}`}>
                  <strong>
                    {leg.airline} {leg.flightNumber} ({leg.travelClass})
                  </strong>{' '}
                  · {leg.duration} mins
                  <div>From: {leg.departure}</div>
                  <div>To: {leg.arrival}</div>
                  {leg.layover && <div>Layover: {leg.layover}</div>}
                </li>
            ))}
          </ol>

          {/* Return */}
          {returnLegs.length > 0 && (
              <>
                <h3>
                  Return Flight · ${flight.return_price} (Total: {flight.return_total_duration} mins)
                </h3>
                <ol className="activity-list">
                  {returnLegs.map((leg, idx) => (
                      <li key={`return-${idx}`}>
                        <strong>
                          {leg.airline} {leg.flightNumber} ({leg.travelClass})
                        </strong>{' '}
                        · {leg.duration} mins
                        <div>From: {leg.departure}</div>
                        <div>To: {leg.arrival}</div>
                        {leg.layover && <div>Layover: {leg.layover}</div>}
                      </li>
                  ))}
                </ol>
              </>
          )}
        </section>

        {/* Daily Itinerary Cards */}
        <div className="itinerary-days">
          {days.map((day, index) => {
            const dayWeather = forecast.find(weather => weather.date === day.date)
            const dayAdvice = advice[day.date]

            return (
                <section
                    className="page-panel"
                    key={day.date}
                    aria-labelledby={`itinerary-day-${index}`}
                >
                  <h2 id={`itinerary-day-${index}`}>
                    Day {index + 1} · <time dateTime={day.date}>{day.date}</time>
                  </h2>

                  <div className="itinerary-weather">
                    <h3>Weather Forecast</h3>
                    {loading ? (
                        <p role="status">Loading weather forecast...</p>
                    ) : error ? (
                        <p role="alert">{error}</p>
                    ) : dayWeather ? (
                        <>
                          <p className="itinerary-weather-condition">{dayWeather.condition}</p>
                          <div className="itinerary-weather-details">
                            <span>High: {dayWeather.highTemperature.toFixed(1)}°F</span>
                            <span>Low: {dayWeather.lowTemperature.toFixed(1)}°F</span>
                            <span>Precipitation: {dayWeather.precipitation.toFixed(2)} in</span>
                          </div>
                          {dayAdvice && (
                              <p className="itinerary-weather-advice">
                                <strong>Weather advisory: </strong>
                                {dayAdvice}
                              </p>
                          )}
                        </>
                    ) : (
                        <p>Weather forecast is unavailable for this date</p>
                    )}
                  </div>

                  <div className="itinerary-meals">
                    <h3>Dining</h3>
                    <dl className="trip-summary">
                      <div>
                        <dt>Breakfast</dt>
                        <dd>{day.restaurants.Breakfast ?? 'Open / Free choice'}</dd>
                      </div>
                      <div>
                        <dt>Lunch</dt>
                        <dd>{day.restaurants.Lunch ?? 'Open / Free choice'}</dd>
                      </div>
                      <div>
                        <dt>Dinner</dt>
                        <dd>{day.restaurants.Dinner ?? 'Open / Free choice'}</dd>
                      </div>
                    </dl>
                  </div>

                  <h3>Activities</h3>
                  <ol className="activity-list">
                    {day.activities.map((activity, activityIndex) => (
                        <li key={`${activityIndex}-${activity.name}`}>
                          <strong>{activity.time}</strong> — {activity.name}
                        </li>
                    ))}
                  </ol>
                </section>
            )
          })}
        </div>

        <div className="page-actions">
          <button
              type="button"
              className="page-button"
              disabled={saveDisabled || isSaved}
              onClick={onSave}
          >
            Save on this browser
          </button>
          <button
              type="button"
              className="page-button secondary"
              onClick={onRegenerate}
          >
            Regenerate plan
          </button>
        </div>

        <div className="page-status" role="status" aria-live="polite">
          {isSaved && <p>This plan is saved on this browser.</p>}
          {saveMessage && <p>{saveMessage}</p>}
        </div>

        <nav className="page-links" aria-label="Itinerary options">
          <a href="#/">Back to the map</a>
          <a href="#/preferences">Edit preferences</a>
          <a href="#/trips">My trips</a>
          <a href="#/flights">Compare flight quotes</a>
        </nav>
      </section>
  )
}