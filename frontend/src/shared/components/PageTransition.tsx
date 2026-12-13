import { Box } from '@mui/material';
import type { ReactNode } from 'react';
import { useLocation } from 'react-router-dom';

interface PageTransitionProps {
  children: ReactNode;
}

/**
 * Smoothly animates page views on route transitions using physics-based ease-out curves.
 */
export function PageTransition({ children }: PageTransitionProps) {
  const location = useLocation();
  return (
    <Box key={location.pathname} className="rf-page-enter">
      {children}
    </Box>
  );
}
