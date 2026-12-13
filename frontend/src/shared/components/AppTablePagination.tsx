import { TablePagination } from '@mui/material';

interface AppTablePaginationProps {
  count: number;
  page: number;
  rowsPerPage: number;
  onPageChange: (nextPage: number) => void;
  onRowsPerPageChange: (nextRowsPerPage: number) => void;
  rowsPerPageOptions?: number[];
}

export function AppTablePagination({
  count,
  page,
  rowsPerPage,
  onPageChange,
  onRowsPerPageChange,
  rowsPerPageOptions = [5, 10, 25, 50],
}: AppTablePaginationProps) {
  return (
    <TablePagination
      component="div"
      count={count}
      page={page}
      rowsPerPage={rowsPerPage}
      rowsPerPageOptions={rowsPerPageOptions}
      onPageChange={(_e, nextPage) => onPageChange(nextPage)}
      onRowsPerPageChange={(e) => {
        onRowsPerPageChange(Number(e.target.value));
        onPageChange(0);
      }}
      labelRowsPerPage="Số dòng/trang:"
      labelDisplayedRows={({ from, to, count: total }) =>
        `${from}–${to} trên ${total !== -1 ? total : `hơn ${to}`}`
      }
      sx={{ borderTop: '1px solid', borderColor: 'divider' }}
    />
  );
}
