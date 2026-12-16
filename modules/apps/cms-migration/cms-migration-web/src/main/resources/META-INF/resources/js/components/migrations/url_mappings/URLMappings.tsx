/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {ClayPaginationBarWithBasicItems} from '@clayui/pagination-bar';
import ClayPanel from '@clayui/panel';
import {useSessionState} from 'frontend-js-components-web';
import {sub} from 'frontend-js-web';
import React, {useState} from 'react';

import {IURLMappings} from '../../../types/Migration';
import URLMappingsTable from './URLMappingsTable';

const PAGE_SIZES = [{label: 20}, {label: 50}, {label: 100}];

export default function URLMappings({
	name,
	numberFormat,
	sessionKey,
	urlMappings: {actionRequiredCount, count, exportURL, itemsURL},
}: {
	name: string;
	numberFormat: Intl.NumberFormat;
	sessionKey: string;
	urlMappings: IURLMappings;
}) {
	const [expanded, setExpanded] = useSessionState<boolean>(sessionKey);
	const [page, setPage] = useState(1);
	const [pageSize, setPageSize] = useState(PAGE_SIZES[0].label);

	return (
		<>
			{!!actionRequiredCount && (
				<div className="mt-2 text-warning">
					{sub(
						Liferay.Language.get(
							'cms-migration-x-url-mappings-must-be-updated-manually'
						),
						numberFormat.format(actionRequiredCount)
					)}
				</div>
			)}

			<ClayPanel
				className="mt-2"
				collapsable
				displayTitle={
					<ClayPanel.Title>
						{sub(
							Liferay.Language.get(
								'cms-migration-x-url-mappings'
							),
							numberFormat.format(count)
						)}
					</ClayPanel.Title>
				}
				displayType="unstyled"
				expanded={!!expanded}
				onExpandedChange={setExpanded}
				showCollapseIcon
				style={
					{
						'--panel-header-collapse-icon-right': '0',
					} as React.CSSProperties
				}
			>
				<ClayPanel.Body>
					<div className="d-flex justify-content-end mb-2">
						<a
							className="btn btn-secondary btn-sm"
							href={exportURL}
						>
							{Liferay.Language.get('cms-migration-download-csv')}

							<span className="sr-only">{` ${name}`}</span>
						</a>
					</div>

					<URLMappingsTable
						expanded={!!expanded}
						itemsURL={itemsURL}
						page={page}
						pageSize={pageSize}
					/>

					{count > PAGE_SIZES[0].label && (
						<ClayPaginationBarWithBasicItems
							active={page}
							activeDelta={pageSize}
							deltas={PAGE_SIZES}
							ellipsisBuffer={1}
							labels={{
								paginationResults: Liferay.Language.get(
									'showing-x-to-x-of-x-entries'
								),
								perPageItems: Liferay.Language.get('x-items'),
								selectPerPageItems:
									Liferay.Language.get('x-items'),
							}}
							onActiveChange={setPage}
							onDeltaChange={(pageSize: number) => {
								setPage(1);
								setPageSize(pageSize);
							}}
							totalItems={count}
						/>
					)}
				</ClayPanel.Body>
			</ClayPanel>
		</>
	);
}
