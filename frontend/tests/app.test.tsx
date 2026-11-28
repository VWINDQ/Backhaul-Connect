import { render, screen, cleanup } from '@testing-library/react';
import { MemoryRouter } from 'react-router';
import { afterEach, expect, it } from 'vitest';
import { App } from '../src/app/App';

afterEach(cleanup);

it('offers a working link to the public workflow section', () => {
  render(<MemoryRouter><App /></MemoryRouter>);
  expect(screen.getByRole('link', { name: 'ดูวิธีทำงาน' })).toHaveAttribute('href', '#workflow');
  expect(screen.getByRole('heading', { name: 'จากคำร้องถึงการยืนยัน' })).toBeVisible();
});

it('provides a return link for an unknown route', () => {
  render(<MemoryRouter initialEntries={['/unknown']}><App /></MemoryRouter>);
  expect(screen.getByRole('heading', { name: 'ไม่พบหน้านี้' })).toBeVisible();
  expect(screen.getByRole('link', { name: 'กลับหน้าแรก' })).toHaveAttribute('href', '/');
});
