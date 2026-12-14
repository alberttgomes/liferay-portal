/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayButton from '@clayui/button';
import ClayIcon from '@clayui/icon';
import ClayLoadingIndicator from '@clayui/loading-indicator';
import {openToast} from 'frontend-js-components-web';
import {escapeHTML, fetch, navigate} from 'frontend-js-web';
import React, {useState} from 'react';

interface IProps {
	name: string;
	openLogsURL: string;
}

export default function MigrationLogsButton({name, openLogsURL}: IProps) {
	const [opening, setOpening] = useState(false);

	const openLogs = async () => {
		setOpening(true);

		try {
			const response = await fetch(openLogsURL, {method: 'POST'});

			const {error, folderURL} = await response.json();

			if (folderURL) {
				navigate(folderURL);

				return;
			}

			openToast({message: escapeHTML(error), type: 'danger'});
		}
		catch {
			openToast({
				message: Liferay.Language.get('an-unexpected-error-occurred'),
				type: 'danger',
			});
		}

		setOpening(false);
	};

	return (
		<ClayButton
			disabled={opening}
			displayType="secondary"
			onClick={openLogs}
			size="sm"
		>
			<span className="inline-item inline-item-before">
				{opening ? (
					<ClayLoadingIndicator
						data-testid="loading-animation"
						displayType="secondary"
						size="sm"
					/>
				) : (
					<ClayIcon symbol="document-default" />
				)}
			</span>

			{Liferay.Language.get('open-logs')}

			<span className="sr-only">{` ${name}`}</span>
		</ClayButton>
	);
}
