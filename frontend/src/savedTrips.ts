import { copyTripDraft, type ItineraryMapResponse } from './itinerary.ts'
import { isTripDraftValid, type TripDraft } from './tripDraft.ts'

export const MAX_SAVED_TRIPS = 20
const key = 'geauxtravel.saved-trips.v2'
export type TripStorage = Pick<Storage, 'getItem' | 'setItem'>
const record = (value: unknown): value is Record<string, unknown> => typeof value === 'object' && value !== null

export interface SavedTrip {
  id: string
  createdAt: string
  preferences: TripDraft
  data: ItineraryMapResponse
}

function readPlan(value: unknown): SavedTrip {
  if (!record(value) || typeof value.id !== 'string' || !value.id || value.id.length > 100
      || typeof value.createdAt !== 'string' || !/^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}\.\d{3}Z$/.test(value.createdAt)
      || !Number.isFinite(Date.parse(value.createdAt)) || new Date(value.createdAt).toISOString() !== value.createdAt) throw new Error('Invalid plan')

  const draft = value.preferences
  if (!record(draft) || !record(draft.destination)
      || typeof draft.destination.latitude !== 'number' || typeof draft.destination.longitude !== 'number'
      || !['startDate', 'endDate', 'budget', 'travelers', 'currency', 'pace', 'notes'].every(field => typeof draft[field] === 'string')
      || !Array.isArray(draft.interests) || !draft.interests.every(item => typeof item === 'string')
      || !isTripDraftValid(draft as TripDraft)) throw new Error('Invalid preferences')
  const preferences = copyTripDraft(draft as TripDraft)

  const data = value.data
  if (!record(data) || !record(data.flight) || !record(data.places)
      || typeof data.places.hotel !== 'string' || typeof data.places.hotelStatus !== 'string'
      || !Array.isArray(data.places.days)) {
    throw new Error('Invalid itinerary data')
  } // <-- ADDED

  const days = data.places.days.map(day => {
    if (!record(day) || typeof day.date !== 'string' || !record(day.restaurants) || !Array.isArray(day.activities)) {
      throw new Error('Invalid day schedule')
    }
    const activities = day.activities.map(act => {
      if (!record(act) || typeof act.name !== 'string' || typeof act.time !== 'string') {
        throw new Error('Invalid activity')
      }
      return { name: act.name, time: act.time }
    })
    return {
      date: day.date,
      weatherStatus: typeof day.weatherStatus === 'string' ? day.weatherStatus : '',
      restaurants: {
        Breakfast: typeof day.restaurants.Breakfast === 'string' ? day.restaurants.Breakfast : null,
        Lunch: typeof day.restaurants.Lunch === 'string' ? day.restaurants.Lunch : null,
        Dinner: typeof day.restaurants.Dinner === 'string' ? day.restaurants.Dinner : null,
      },
      activities,
    }
  })

  return {
    id: value.id,
    createdAt: value.createdAt,
    preferences,
    data: {
      flight: { ...(data.flight as Record<string, string | number>) },
      places: {
        hotel: data.places.hotel,
        hotelStatus: data.places.hotelStatus,
        days,
      },
    },
  }
}

function readPlans(value: unknown): SavedTrip[] {
  if (!Array.isArray(value) || value.length > MAX_SAVED_TRIPS) throw new Error('Invalid saved trips')
  const trips = value.map(readPlan)
  if (new Set(trips.map(trip => trip.id)).size !== trips.length) throw new Error('Duplicate saved trips')
  return trips
}

export function readSavedTrips(storage: TripStorage): { trips: SavedTrip[]; error: string | null } {
  try {
    const raw = storage.getItem(key)
    if (raw === null) return { trips: [], error: null }
    if (raw.length > 1000000) throw new Error('Saved data too large')
    const data: unknown = JSON.parse(raw)
    if (!record(data) || data.version !== 1) throw new Error('Unsupported data')
    return { trips: readPlans(data.trips), error: null }
  } catch {
    return { trips: [], error: 'Saved trips could not be read. Nothing has been overwritten.' }
  }
}

export function writeSavedTrips(storage: TripStorage, trips: SavedTrip[]): string | null {
  try {
    const serialized = JSON.stringify({ version: 1, trips: readPlans(trips) })
    if (serialized.length > 1000000) throw new Error('Saved data too large')
    storage.setItem(key, serialized)
    return null
  } catch {
    return 'Could not save this change. Your browser storage may be unavailable or full.'
  }
}
