import { CssBaseline, ThemeProvider, createTheme } from '@mui/material';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { useState, type ReactNode } from 'react';
import { BrowserRouter } from 'react-router-dom';

const SMOOTH_EASE = 'cubic-bezier(0.22, 1, 0.36, 1)';

const theme = createTheme({
  palette: {
    mode: 'light',
    primary: {
      main: '#059669',
      dark: '#047857',
      light: '#34d399',
    },
    secondary: {
      main: '#0f172a',
    },
    background: {
      default: '#f8fafc',
      paper: '#ffffff',
    },
  },
  typography: {
    fontFamily: "'Be Vietnam Pro', -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif",
    h4: { letterSpacing: '-0.02em' },
    h5: { letterSpacing: '-0.015em' },
    h6: { letterSpacing: '-0.01em' },
    button: {
      textTransform: 'none',
      fontWeight: 600,
    },
  },
  shape: {
    borderRadius: 14,
  },
  components: {
    MuiButton: {
      styleOverrides: {
        root: {
          borderRadius: 10,
          transition: `transform 0.2s ${SMOOTH_EASE}, box-shadow 0.24s ${SMOOTH_EASE}, background-color 0.2s ease, border-color 0.2s ease`,
          '&:active': {
            transform: 'scale(0.97)',
          },
        },
        contained: {
          boxShadow: '0 4px 12px -2px rgba(5, 150, 105, 0.25)',
          '&:hover': {
            boxShadow: '0 8px 18px -4px rgba(5, 150, 105, 0.38)',
            transform: 'translateY(-1px)',
          },
        },
      },
    },
    MuiCard: {
      styleOverrides: {
        root: {
          borderColor: 'rgba(226, 232, 240, 0.9)',
          transition: `transform 0.28s ${SMOOTH_EASE}, box-shadow 0.28s ${SMOOTH_EASE}, border-color 0.22s ease`,
        },
      },
    },
    MuiChip: {
      styleOverrides: {
        root: {
          fontWeight: 600,
          transition: `transform 0.18s ${SMOOTH_EASE}, background-color 0.18s ease`,
        },
      },
    },
    MuiTableRow: {
      styleOverrides: {
        root: {
          transition: 'background-color 0.18s ease',
        },
      },
    },
    MuiListItemButton: {
      styleOverrides: {
        root: {
          transition: `background-color 0.22s ease, transform 0.22s ${SMOOTH_EASE}, color 0.2s ease`,
        },
      },
    },
    MuiDialog: {
      styleOverrides: {
        paper: {
          borderRadius: 18,
          boxShadow: '0 24px 56px -12px rgba(15, 23, 42, 0.24)',
        },
      },
    },
    MuiDrawer: {
      styleOverrides: {
        paper: {
          boxShadow: '-12px 0 40px -8px rgba(15, 23, 42, 0.16)',
        },
      },
    },
    MuiOutlinedInput: {
      styleOverrides: {
        root: {
          borderRadius: 10,
          transition: 'box-shadow 0.2s ease, border-color 0.2s ease',
          '&.Mui-focused': {
            boxShadow: '0 0 0 3px rgba(16, 185, 129, 0.14)',
          },
        },
      },
    },
  },
});

interface AppProvidersProps {
  children: ReactNode;
}

export function AppProviders({ children }: AppProvidersProps) {
  const [queryClient] = useState(
    () =>
      new QueryClient({
        defaultOptions: {
          queries: {
            retry: 1,
            refetchOnWindowFocus: false,
          },
        },
      }),
  );

  return (
    <QueryClientProvider client={queryClient}>
      <ThemeProvider theme={theme}>
        <CssBaseline />
        <BrowserRouter>{children}</BrowserRouter>
      </ThemeProvider>
    </QueryClientProvider>
  );
}
