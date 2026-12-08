import { useEffect, useState } from 'react'
import { apiRequest } from './client.js'

export function useApiData(path, token) {
  const [data, setData] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [revision, setRevision] = useState(0)

  useEffect(() => {
    let active = true
    apiRequest(path, { token })
      .then(result => { if (active) setData(result) })
      .catch(requestError => { if (active) setError(requestError.message) })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [path, token, revision])

  return { data, setData, loading, error, reload: () => setRevision(value => value + 1) }
}