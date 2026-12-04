import { render, screen, cleanup } from '@testing-library/react';
import { MemoryRouter } from 'react-router';
import { afterEach, expect, it } from 'vitest';
import { App } from '../src/app/App';

afterEach(cleanup);

it('shows the public workflow without a jump link', () => {
  render(<MemoryRouter><App /></MemoryRouter>);
  expect(screen.queryByRole('link', { name: 'ดูวิธีทำงาน' })).toBeNull();
  expect(screen.getByRole('heading', { name: 'จากคำร้องถึงการยืนยัน' })).toBeVisible();
});

it('provides a return link for an unknown route', () => {
  render(<MemoryRouter initialEntries={['/unknown']}><App /></MemoryRouter>);
  expect(screen.getByRole('heading', { name: 'ไม่พบหน้านี้' })).toBeVisible();
  expect(screen.getByRole('link', { name: 'กลับหน้าแรก' })).toHaveAttribute('href', '/');
});
