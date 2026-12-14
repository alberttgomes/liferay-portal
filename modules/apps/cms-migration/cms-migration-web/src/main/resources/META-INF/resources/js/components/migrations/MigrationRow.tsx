/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayAlert from '@clayui/alert';
import ClayLabel from '@clayui/label';
import ClayLayout from '@clayui/layout';
import {sub} from 'frontend-js-web';
import React from 'react';

import {IMigration} from '../../types/Migration';
import MigrationCounts from './MigrationCounts';
import MigrationLogsButton from './MigrationLogsButton';
import MigrationMessages from './MigrationMessages';
import MigrationProgress from './MigrationProgress';
import URLMappings from './url_mappings/URLMappings';

interface IProps {
	migration: IMigration;
	numberFormat: Intl.NumberFormat;
}

function MigrationRow({migration, numberFormat}: IProps) {
	const {
		backgroundTaskId,
		completed,
		counts,
		createDate,
		errors,
		inProgress,
		itemTitle,
		name,
		openLogsURL,
		phaseLabel,
		progress,
		statusDisplayType,
		statusLabel,
		successful,
		targetSpaceName,
		urlMappings,
		warnings,
	} = migration;

	return (
		<div className="border-bottom cms-migration-row mb-3 pb-3">
			<ClayLayout.ContentRow
				className="flex-md-nowrap flex-wrap"
				noGutters="x"
				padded
				verticalAlign="center"
			>
				<ClayLayout.ContentCol
					className="cms-migration-row-title"
					expand
				>
					<h3 className="h4">{name}</h3>

					{targetSpaceName && (
						<div>
							{sub(
								Liferay.Language.get('x-colon-y'),
								Liferay.Language.get(
									'cms-migration-target-space'
								),
								targetSpaceName
							)}
						</div>
					)}

					<div className="text-secondary">{createDate}</div>
				</ClayLayout.ContentCol>

				<ClayLayout.ContentCol>
					<ClayLabel displayType={statusDisplayType}>
						{statusLabel}
					</ClayLabel>
				</ClayLayout.ContentCol>

				{openLogsURL && (
					<ClayLayout.ContentCol>
						<MigrationLogsButton
							name={name}
							openLogsURL={openLogsURL}
						/>
					</ClayLayout.ContentCol>
				)}
			</ClayLayout.ContentRow>

			{inProgress && (
				<MigrationProgress
					itemTitle={itemTitle}
					phaseLabel={phaseLabel}
					progress={progress}
				/>
			)}

			{completed && (
				<>
					<MigrationCounts
						counts={counts}
						numberFormat={numberFormat}
					/>

					{successful && (
						<ClayAlert
							displayType="info"
							title={Liferay.Language.get('info')}
						>
							{Liferay.Language.get(
								'cms-migration-reindex-required-alert'
							)}
						</ClayAlert>
					)}

					<MigrationMessages
						className="text-danger"
						label={sub(
							Liferay.Language.get('cms-migration-x-errors'),
							numberFormat.format(errors.length)
						)}
						messages={errors}
						sessionKey={`cms-migration-errors-expanded-${backgroundTaskId}`}
					/>

					<MigrationMessages
						className="text-warning"
						label={sub(
							Liferay.Language.get('cms-migration-x-warnings'),
							numberFormat.format(warnings.length)
						)}
						messages={warnings}
						sessionKey={`cms-migration-warnings-expanded-${backgroundTaskId}`}
					/>

					{urlMappings && (
						<URLMappings
							name={name}
							numberFormat={numberFormat}
							sessionKey={`cms-migration-url-mappings-expanded-${backgroundTaskId}`}
							urlMappings={urlMappings}
						/>
					)}
				</>
			)}
		</div>
	);
}

export default React.memo(MigrationRow, ({migration}) => migration.completed);
