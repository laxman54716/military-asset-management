import { useState, useEffect } from 'react';
import api from '../services/api';

/**
 * Fetches bases and equipment types once for filter bars and transaction forms.
 */
export function useLookupData() {
  const [bases, setBases] = useState([]);
  const [equipmentTypes, setEquipmentTypes] = useState([]);

  useEffect(() => {
    let active = true;
    Promise.all([api.get('/bases'), api.get('/equipment-types')])
      .then(([bRes, eRes]) => {
        if (!active) return;
        setBases(bRes.data.data || []);
        setEquipmentTypes(eRes.data.data || []);
      })
      .catch(() => {});
    return () => { active = false; };
  }, []);

  return { bases, equipmentTypes };
}
