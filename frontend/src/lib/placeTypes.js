import { Building2, Landmark, Mail, Pill, Store, UtensilsCrossed } from 'lucide-react';

export const PLACE_TYPES = {
  PHARMACY: { label: 'Pharmacy', icon: Pill },
  POST_OFFICE: { label: 'Post office', icon: Mail },
  BANK: { label: 'Bank', icon: Landmark },
  UNIVERSITY_RESTAURANT: { label: 'University restaurant', short: 'Resto U', icon: UtensilsCrossed },
  ADMINISTRATION: { label: 'Administration', icon: Building2 },
  OTHER: { label: 'Other', icon: Store },
};
