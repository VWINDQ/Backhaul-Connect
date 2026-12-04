import { expect, it } from 'vitest';
import { render, screen } from '@testing-library/react';
import { RoutingAttribution } from '../src/components/workspace/RoutingAttribution';

it('credits actual LIVE routing and map licensing without attributing FIXTURE calculations to OSRM', () => {
  const view = render(<RoutingAttribution live />);
  expect(screen.getByRole('link', { name: 'OSRM' })).toHaveAttribute('href', 'https://project-osrm.org/');
  expect(screen.getByRole('link', { name: 'OpenStreetMap contributors (ODbL)' }))
    .toHaveAttribute('href', 'https://www.openstreetmap.org/copyright');
  expect(screen.getByRole('link', { name: 'แก้ไขแผนที่' })).toHaveAttribute('href', 'https://www.openstreetmap.org/fixthemap');
  view.rerender(<RoutingAttribution live={false} />);
  expect(view.container).toBeEmptyDOMElement();
});
