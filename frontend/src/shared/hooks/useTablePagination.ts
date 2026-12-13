import { useEffect, useMemo, useState } from 'react';

export function useTablePagination<T>(items: T[], initialRowsPerPage = 10) {
  const [page, setPage] = useState(0);
  const [rowsPerPage, setRowsPerPage] = useState(initialRowsPerPage);

  useEffect(() => {
    const maxPage = Math.max(0, Math.ceil(items.length / rowsPerPage) - 1);
    if (page > maxPage) {
      setPage(0);
    }
  }, [items.length, page, rowsPerPage]);

  const paginatedItems = useMemo(() => {
    const start = page * rowsPerPage;
    return items.slice(start, start + rowsPerPage);
  }, [items, page, rowsPerPage]);

  return {
    page,
    rowsPerPage,
    setPage,
    setRowsPerPage,
    paginatedItems,
    totalCount: items.length,
  };
}
