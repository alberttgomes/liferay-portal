/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayLabel from '@clayui/label';
import ClayTable from '@clayui/table';
import React from 'react';

import {IURLMapping} from '../../../types/Migration';

interface IProps {
	urlMapping: IURLMapping;
}

export default function URLMappingRow({
	urlMapping: {actionRequired, newURL, oldURL, statusLabel, type},
}: IProps) {
	return (
		<ClayTable.Row>
			<ClayTable.Cell className="text-nowrap">{type}</ClayTable.Cell>

			<ClayTable.Cell className="text-break">{oldURL}</ClayTable.Cell>

			<ClayTable.Cell className="text-break">{newURL}</ClayTable.Cell>

			<ClayTable.Cell>
				<ClayLabel
					displayType={actionRequired ? 'warning' : 'secondary'}
				>
					{statusLabel}
				</ClayLabel>
			</ClayTable.Cell>
		</ClayTable.Row>
	);
}
