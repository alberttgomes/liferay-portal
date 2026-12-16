/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayLoadingIndicator from '@clayui/loading-indicator';
import ClayTable from '@clayui/table';
import {createResourceURL, fetch} from 'frontend-js-web';
import React, {useEffect, useState} from 'react';

import {IURLMapping} from '../../../types/Migration';
import URLMappingRow from './URLMappingRow';

interface IProps {
	expanded: boolean;
	itemsURL: string;
	page: number;
	pageSize: number;
}

export default function URLMappingsTable({
	expanded,
	itemsURL,
	page,
	pageSize,
}: IProps) {
	const [error, setError] = useState(false);
	const [items, setItems] = useState<IURLMapping[] | null>(null);

	useEffect(() => {
		if (!expanded) {
			return;
		}

		const abortController = new AbortController();

		setError(false);
		setItems(null);

		fetch(createResourceURL(itemsURL, {page, pageSize}).toString(), {
			signal: abortController.signal,
		})
			.then((response: Response) => response.json())
			.then(({items}: {items: IURLMapping[]}) => {
				if (!abortController.signal.aborted) {
					setItems(items);
				}
			})
			.catch(() => {
				if (!abortController.signal.aborted) {
					setError(true);
				}
			});

		return () => abortController.abort();
	}, [expanded, itemsURL, page, pageSize]);

	if (error) {
		return (
			<div className="text-danger">
				{Liferay.Language.get('an-unexpected-error-occurred')}
			</div>
		);
	}

	if (!items) {
		return <ClayLoadingIndicator />;
	}

	return (
		<ClayTable borderless hover={false} responsive>
			<ClayTable.Head>
				<ClayTable.Row>
					<ClayTable.Cell headingCell>
						{Liferay.Language.get('type')}
					</ClayTable.Cell>

					<ClayTable.Cell expanded headingCell>
						{Liferay.Language.get('cms-migration-old-url')}
					</ClayTable.Cell>

					<ClayTable.Cell expanded headingCell>
						{Liferay.Language.get('cms-migration-new-url')}
					</ClayTable.Cell>

					<ClayTable.Cell headingCell>
						{Liferay.Language.get('status')}
					</ClayTable.Cell>
				</ClayTable.Row>
			</ClayTable.Head>

			<ClayTable.Body>
				{items.map((urlMapping, index) => (
					<URLMappingRow key={index} urlMapping={urlMapping} />
				))}
			</ClayTable.Body>
		</ClayTable>
	);
}
